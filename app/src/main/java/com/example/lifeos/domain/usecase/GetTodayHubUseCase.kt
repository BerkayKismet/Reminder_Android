package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.ContactDueCalculator
import com.example.lifeos.domain.HabitWeekProgress
import com.example.lifeos.domain.MaintenanceDueCalculator
import com.example.lifeos.domain.TaskStatsCalculator
import com.example.lifeos.domain.TodayLoadCalculator
import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHabitStatus
import com.example.lifeos.domain.model.TodayHub
import com.example.lifeos.domain.model.isHabitPausedOn
import com.example.lifeos.domain.model.supportsHabitPause
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.JournalRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GetTodayHubUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val personRepository: PersonRepository,
    private val assetRepository: AssetRepository,
    private val journalRepository: JournalRepository,
) {
    fun observe(today: LocalDate = LocalDate.now()): Flow<TodayHub> {
        val inboxFlows = combine(
            taskRepository.observeInboxNotes(),
            taskRepository.observeUndatedInbox(),
        ) { notes, undated -> notes to undated }
        val timedAndNotes = combine(
            taskRepository.getTasksByDate(today),
            taskRepository.getOverdueTasks(before = today),
            habitRepository.observeActiveHabits(),
            habitRepository.observeAllCompletions(),
            inboxFlows,
        ) { todayItems, overdue, habits, completions, inbox ->
            TodayHubInputs(
                todayItems = todayItems,
                overdue = overdue,
                habits = habits,
                completions = completions,
                notes = inbox.first,
                undated = inbox.second,
            )
        }
        val peopleAssetsJournal = combine(
            personRepository.observeActivePeople(),
            assetRepository.observeActiveAssets(),
            journalRepository.observeEntryForDate(today),
        ) { people, assets, journal ->
            PeopleAssetsJournal(people = people, assets = assets, journal = journal)
        }
        return combine(
            timedAndNotes,
            taskRepository.observeContextReminders(),
            peopleAssetsJournal,
        ) { (todayItems, overdue, habits, completions, notes, undated), contextReminders, (people, assets, journal) ->
            val todayCompletionByHabit = completions
                .asSequence()
                .filter { completion -> completion.date == today }
                .associateBy { it.habitId }
            val completionsByHabit = completions.groupBy { it.habitId }
            val timedItems = todayItems.filter { item ->
                (item.kind != LifeItemKind.HABIT) &&
                    (item.kind != LifeItemKind.NOTE) &&
                    (item.kind != LifeItemKind.REMINDER) &&
                    !item.isArchived
            }
            val todayLoad = TodayLoadCalculator.summarize(
                timedItems.filter { !it.isCompleted },
            )
            TodayHub(
                overdueTasks = overdue.filter {
                    (it.kind != LifeItemKind.HABIT) &&
                        (it.kind != LifeItemKind.NOTE) &&
                        (it.kind != LifeItemKind.REMINDER)
                },
                todayTasks = timedItems.filter { it.kind == LifeItemKind.TASK },
                todayEvents = timedItems.filter { it.kind == LifeItemKind.EVENT },
                undatedInbox = undated.filter(UndatedInboxRules::belongsInUndatedInbox),
                inboxNotes = notes.filter { !it.isArchived },
                habits = habits.map { habit ->
                    val target = habit.habitTargetPerDay.coerceAtLeast(1)
                    val weekTarget = HabitWeekProgress.normalizeTargetPerWeek(habit.habitTargetPerWeek)
                    val count = todayCompletionByHabit[habit.id]?.count ?: 0
                    val doneDates = completionsByHabit[habit.id]
                        .orEmpty()
                        .asSequence()
                        .filter { it.count >= target && !habit.isHabitPausedOn(it.date) }
                        .map { it.date }
                        .toSet()
                    TodayHabitStatus(
                        habit = habit,
                        completionCount = count,
                        targetPerDay = target,
                        streakDays = TaskStatsCalculator.streakDays(
                            doneDates, today, pauses = habit.habitPauses.takeIf { habit.supportsHabitPause }.orEmpty(),
                        ),
                        isPaused = habit.isHabitPausedOn(today),
                        weekDaysDone = HabitWeekProgress.daysMetThisWeek(doneDates, today),
                        targetPerWeek = weekTarget,
                        hasQuickCompletion = (todayCompletionByHabit[habit.id]?.quickAmount ?: 0) > 0,
                    )
                },
                contextReminders = contextReminders.filter { !it.isArchived && !it.isCompleted },
                contactDuePeople = ContactDueCalculator.filterDue(people, today),
                maintenanceDueAssets = MaintenanceDueCalculator.filterDue(assets, today),
                todayJournal = journal,
                estimatedLoadMinutes = todayLoad.estimatedMinutes,
                estimatedLoadTaskCount = todayLoad.tasksWithEstimate,
            )
        }
    }

    private data class TodayHubInputs(
        val todayItems: List<Task>,
        val overdue: List<Task>,
        val habits: List<Task>,
        val completions: List<HabitCompletion>,
        val notes: List<Task>,
        val undated: List<Task>,
    )

    private data class PeopleAssetsJournal(
        val people: List<Person>,
        val assets: List<Asset>,
        val journal: JournalEntry?,
    )
}
