package com.example.lifeos.domain

import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.ProjectTaskColumn
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

sealed interface SearchQuestion {
    data class Waiting(
        val from: LocalDate,
        val through: LocalDate,
        val person: String = "",
    ) : SearchQuestion

    data class Availability(val date: LocalDate, val minutes: Int) : SearchQuestion
}

data class WaitingSearchResult(val task: Task, val person: Person?)

object SearchQuestionRules {
    private val waitingQuestion = Regex(
        "(?:(bu hafta|gelecek hafta|bugun|yarin) )?kimden (?:yanit|cevap) bekliyorum",
    )
    private val availabilityQuestion = Regex(
        "(bugun|yarin) (\\d+) (?:dakikalik|dk) (?:boslugum|bosluk) ne zaman",
    )
    const val MAX_DURATION_MINUTES = 24 * 60

    fun parse(query: String, today: LocalDate): SearchQuestion? {
        val text = SearchTextRules.fold(query.trim()).trimEnd('?', ' ').replace(Regex("\\s+"), " ")
        waitingQuestion.matchEntire(text)?.let { match ->
            val from = when (match.groupValues[1]) {
                "bugun" -> today
                "yarin" -> today.plusDays(1)
                "gelecek hafta" -> HabitWeekProgress.weekStartMonday(today).plusWeeks(1)
                else -> HabitWeekProgress.weekStartMonday(today)
            }
            val through = when (match.groupValues[1]) {
                "bugun", "yarin" -> from
                else -> HabitWeekProgress.weekEndSunday(from)
            }
            return SearchQuestion.Waiting(from, through)
        }
        val match = availabilityQuestion.matchEntire(text) ?: return null
        val minutes = match.groupValues[2].toIntOrNull()
            ?.takeIf { it in 1..MAX_DURATION_MINUTES } ?: return null
        val date = if (match.groupValues[1] == "yarin") today.plusDays(1) else today
        return SearchQuestion.Availability(date, minutes)
    }

    fun waitingResults(
        question: SearchQuestion.Waiting,
        tasks: List<Task>,
        people: List<Person>,
    ): List<WaitingSearchResult> {
        val peopleById = people.associateBy(Person::id)
        return tasks.asSequence()
            .filter { task ->
                val date = task.date
                ProjectTaskColumn.isWaitingForPerson(task) && date != null &&
                    date in question.from..question.through
            }
            .map { WaitingSearchResult(it, peopleById[it.personId]) }
            .filter {
                question.person.isBlank() ||
                    SearchTextRules.contains(it.person?.displayName.orEmpty(), question.person)
            }
            .sortedWith(compareBy({ it.task.date }, { it.task.notificationTime }, { it.task.id }))
            .toList()
    }
}
