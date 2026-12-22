package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.PlanBlockMove
import com.example.lifeos.domain.usecase.RescheduleTaskDateUseCase
import java.time.LocalDate
import java.time.LocalTime

data class SearchMoveCommand(val title: String, val date: LocalDate, val time: LocalTime)

object SearchMoveCommandRules {
    private val syntax = Regex(
        """(.+?) (bugun|yarin) ([0-9]{1,2})[.:]([0-9]{2})(?:['’]?(?:e|a|ye|ya))? tasi[.!]?""",
    )
    private val spaces = Regex("\\s+")
    private val accusativeSuffixes = listOf("i", "u", "yi", "yu", "ni", "nu")

    fun parse(query: String, today: LocalDate): SearchMoveCommand? {
        val match = syntax.matchEntire(normalize(query)) ?: return null
        val (title, day, hours, minutes) = match.destructured
        val hour = hours.toInt().takeIf { it in 0..23 } ?: return null
        val minute = minutes.toInt().takeIf { it in 0..59 } ?: return null
        val date = if (day == "yarin") today.plusDays(1) else today
        return SearchMoveCommand(title, date, LocalTime.of(hour, minute))
    }

    fun candidates(command: SearchMoveCommand, tasks: List<Task>): List<Task> {
        val term = command.title
        val quoted = term.length >= 2 && term.first() == '"' && term.last() == '"'
        val titles = if (quoted) {
            setOf(term.substring(1, term.lastIndex).trim())
        } else {
            buildSet {
                add(term)
                for (suffix in accusativeSuffixes) {
                    if (term.endsWith(suffix)) add(term.removeSuffix(suffix).trimEnd('\'', '’'))
                }
            }
        }
        return tasks.filter {
            it.kind == LifeItemKind.TASK &&
                RescheduleTaskDateUseCase.canMovePlanBlock(it) &&
                normalize(it.title) in titles
        }.sortedWith(compareBy(Task::date, Task::planTime, Task::id))
    }

    fun preview(command: SearchMoveCommand, task: Task): PlanBlockMove =
        PlanBlockMove(task, task.movedToPlanSlot(command.date, command.time))

    private fun normalize(text: String): String = SearchTextRules.fold(text.trim()).replace(spaces, " ")
}
