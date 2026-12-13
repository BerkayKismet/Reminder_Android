package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.ContactDueCalculator
import com.example.lifeos.domain.MaintenanceDueCalculator
import com.example.lifeos.domain.TodayLoadCalculator
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHabitStatus
import com.example.lifeos.domain.model.TodayHub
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
        val timedAndNotes = combine(
            taskRepository.getTasksByDate(today),
            taskRepository.getOverdueTasks(before = today),
            habitRepository.observeActiveHabits(),
            habitRepository.observeCompletionsForDate(today),
            taskRepository.observeInboxNotes(),
        ) { todayItems, overdue, habits, completions, notes ->
            TodayHubInputs(
                todayItems = todayItems,
                overdue = overdue,
                habits = habits,
                completions = completions,
                notes = notes,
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
        ) { inputs, contextReminders, links ->
            val completionByHabit = inputs.completions.associateBy { it.habitId }
            val timedItems = inputs.todayItems.filter { item ->
                (item.kind != LifeItemKind.HABIT) &&
                    (item.kind != LifeItemKind.NOTE) &&
                    (item.kind != LifeItemKind.REMINDER) &&
                    !item.isArchived
            }
            val todayLoad = TodayLoadCalculator.summarize(
                timedItems.filter { !it.isCompleted },
            )
            TodayHub(
                overdueTasks = inputs.overdue.filter {
                    (it.kind != LifeItemKind.HABIT) &&
                        (it.kind != LifeItemKind.NOTE) &&
                        (it.kind != LifeItemKind.REMINDER)
                },
                todayTasks = timedItems.filter { it.kind == LifeItemKind.TASK },
                todayEvents = timedItems.filter { it.kind == LifeItemKind.EVENT },
                inboxNotes = inputs.notes.filter { !it.isArchived },
                habits = inputs.habits.map { habit ->
                    val count = completionByHabit[habit.id]?.count ?: 0
                    TodayHabitStatus(
                        habit = habit,
                        completionCount = count,
                        targetPerDay = habit.habitTargetPerDay.coerceAtLeast(1),
                    )
                },
                contextReminders = contextReminders.filter { !it.isArchived && !it.isCompleted },
                contactDuePeople = ContactDueCalculator.filterDue(links.people, today),
                maintenanceDueAssets = MaintenanceDueCalculator.filterDue(links.assets, today),
                todayJournal = links.journal,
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
    )

    private data class PeopleAssetsJournal(
        val people: List<Person>,
        val assets: List<Asset>,
        val journal: JournalEntry?,
    )
}
