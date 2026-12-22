package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.GoalProgressCalculator
import com.example.lifeos.domain.HabitWeekProgress
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GetTodayHubUseCaseTest {

    private val today = LocalDate.of(2026, 3, 10)

    @Test
    fun observe_splitsTimedItemsAndFiltersNoise() = runBlocking {
        val todayTask = task(1, "Görev", LifeItemKind.TASK, estimatedMinutes = 30)
        val todayEvent = task(2, "Toplantı", LifeItemKind.EVENT, estimatedMinutes = 45)
        val habitNoise = task(3, "Su", LifeItemKind.HABIT)
        val noteNoise = task(4, "Not", LifeItemKind.NOTE)
        val reminderNoise = task(5, "Hatırlat", LifeItemKind.REMINDER)
        val archivedTask = task(6, "Eski", LifeItemKind.TASK, archived = true)
        val completedTimed = task(7, "Bitti", LifeItemKind.TASK, completed = true, estimatedMinutes = 20)

        val overdueTask = task(10, "Gecikmiş", LifeItemKind.TASK, date = today.minusDays(2))
        val overdueNote = task(11, "Eski not", LifeItemKind.NOTE, date = today.minusDays(3))

        val inboxNote = task(20, "Inbox", LifeItemKind.NOTE)
        val archivedNote = task(21, "Arşiv not", LifeItemKind.NOTE, archived = true)

        val openReminder = task(30, "Wi‑Fi", LifeItemKind.REMINDER)
        val doneReminder = task(31, "Bitti hatırlatma", LifeItemKind.REMINDER, completed = true)

        val habit = task(40, "Yürü", LifeItemKind.HABIT, habitTarget = 2)
        val journal = JournalEntry(id = 1L, entryDate = today, body = "İyi bir gün")

        val people = FakePersonRepository()
        people.insertPerson(
            Person(
                displayName = "Ali",
                preferredContactEveryDays = 7,
                lastContactAt = today.minusDays(10),
            ),
        )
        people.insertPerson(
            Person(
                displayName = "Veli",
                preferredContactEveryDays = 30,
                lastContactAt = today.minusDays(1),
            ),
        )

        val assets = FakeAssetRepository()
        assets.insertAsset(
            Asset(
                displayName = "Araba",
                nextMaintenanceAt = today.plusDays(3),
            ),
        )
        assets.insertAsset(
            Asset(
                displayName = "Klima",
                nextMaintenanceAt = today.plusDays(30),
            ),
        )

        val useCase = GetTodayHubUseCase(
            taskRepository = HubTaskRepository(
                todayItems = listOf(
                    todayTask,
                    todayEvent,
                    habitNoise,
                    noteNoise,
                    reminderNoise,
                    archivedTask,
                    completedTimed,
                ),
                overdue = listOf(overdueTask, overdueNote),
                notes = listOf(inboxNote, archivedNote),
                contextReminders = listOf(openReminder, doneReminder),
            ),
            habitRepository = FakeHabitRepository(
                habits = listOf(habit),
                completions = listOf(
                    HabitCompletion(habitId = habit.id, date = today, count = 1),
                ),
            ),
            personRepository = people,
            assetRepository = assets,
            journalRepository = FakeJournalRepository(journal),
        )

        val hub = useCase.observe(today).first()

        assertEquals(listOf(todayTask.id, completedTimed.id), hub.todayTasks.map { it.id })
        assertEquals(listOf(todayEvent.id), hub.todayEvents.map { it.id })
        assertEquals(listOf(overdueTask.id), hub.overdueTasks.map { it.id })
        assertEquals(listOf(inboxNote.id), hub.inboxNotes.map { it.id })
        assertEquals(listOf(openReminder.id), hub.contextReminders.map { it.id })

        assertEquals(1, hub.habits.size)
        assertEquals(1, hub.habits.single().completionCount)
        assertEquals(2, hub.habits.single().targetPerDay)
        assertFalse(hub.habits.single().isDoneForToday)

        assertEquals(listOf("Ali"), hub.contactDuePeople.map { it.displayName })
        assertEquals(listOf("Araba"), hub.maintenanceDueAssets.map { it.displayName })
        assertEquals(journal, hub.todayJournal)

        // Açık timed: todayTask(30) + todayEvent(45); completedTimed yük hesabına girmez
        assertEquals(75, hub.estimatedLoadMinutes)
        assertEquals(2, hub.estimatedLoadTaskCount)
    }

    @Test
    fun pausedHabitPreservesStreakWithoutContributingToTargets() = runBlocking {
        val monday = HabitWeekProgress.weekStartMonday(today)
        val paused = task(40, "Reading", LifeItemKind.HABIT).copy(
            habitPauses = listOf(HabitPause(today, today.plusDays(4))),
            habitTargetPerWeek = 5,
        )
        val medication = task(41, "Medication", LifeItemKind.HABIT).copy(isMedication = true)
        val logs = listOf(
            HabitCompletion(habitId = paused.id, date = monday, count = 1),
            HabitCompletion(habitId = paused.id, date = today, count = 1),
        )
        val hub = GetTodayHubUseCase(
            taskRepository = HubTaskRepository(),
            habitRepository = FakeHabitRepository(habits = listOf(paused, medication), completions = logs),
            personRepository = FakePersonRepository(),
            assetRepository = FakeAssetRepository(),
            journalRepository = FakeJournalRepository(null),
        ).observe(today).first()

        val status = hub.habits.first()
        assertTrue(status.isPaused)
        assertFalse(status.needsCompletion)
        assertFalse(status.isDoneForToday)
        assertEquals(1, status.streakDays)
        assertEquals(1, status.weekDaysDone)
        assertTrue(hub.habits.last().needsCompletion)

        val goal = Goal(title = "Reading", categoryId = 1, startDate = monday, linkedHabitId = paused.id, metricTarget = 5)
        assertEquals(1, GoalProgressCalculator.progress(goal, logs, listOf(paused), today).numerator)
    }

    @Test
    fun observe_emptySources_emitsEmptyHub() = runBlocking {
        val useCase = GetTodayHubUseCase(
            taskRepository = HubTaskRepository(),
            habitRepository = FakeHabitRepository(),
            personRepository = FakePersonRepository(),
            assetRepository = FakeAssetRepository(),
            journalRepository = FakeJournalRepository(null),
        )

        val hub = useCase.observe(today).first()

        assertTrue(hub.todayTasks.isEmpty())
        assertTrue(hub.todayEvents.isEmpty())
        assertTrue(hub.overdueTasks.isEmpty())
        assertTrue(hub.inboxNotes.isEmpty())
        assertTrue(hub.habits.isEmpty())
        assertTrue(hub.contextReminders.isEmpty())
        assertTrue(hub.contactDuePeople.isEmpty())
        assertTrue(hub.maintenanceDueAssets.isEmpty())
        assertNull(hub.todayJournal)
        assertEquals(0, hub.estimatedLoadMinutes)
        assertEquals(0, hub.estimatedLoadTaskCount)
    }

    @Test
    fun observe_habitTargetCoercesToAtLeastOne() = runBlocking {
        val habit = task(1, "Su", LifeItemKind.HABIT, habitTarget = 0)
        val useCase = GetTodayHubUseCase(
            taskRepository = HubTaskRepository(),
            habitRepository = FakeHabitRepository(habits = listOf(habit)),
            personRepository = FakePersonRepository(),
            assetRepository = FakeAssetRepository(),
            journalRepository = FakeJournalRepository(null),
        )

        val hub = useCase.observe(today).first()

        assertEquals(1, hub.habits.single().targetPerDay)
        assertTrue(hub.habits.single().isDoneForToday.not())
    }

    @Test
    fun observe_habitWeeklyTargetShowsWeekProgress() = runBlocking {
        val habit = task(1, "Yürü", LifeItemKind.HABIT, habitTarget = 1, habitWeekTarget = 5)
        val monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        val useCase = GetTodayHubUseCase(
            taskRepository = HubTaskRepository(),
            habitRepository = FakeHabitRepository(
                habits = listOf(habit),
                completions = listOf(
                    HabitCompletion(habitId = 1L, date = monday, count = 1),
                    HabitCompletion(habitId = 1L, date = monday.plusDays(1), count = 1),
                    HabitCompletion(habitId = 1L, date = monday.plusDays(2), count = 1),
                ),
            ),
            personRepository = FakePersonRepository(),
            assetRepository = FakeAssetRepository(),
            journalRepository = FakeJournalRepository(null),
        )

        val hub = useCase.observe(monday.plusDays(2)).first()
        val status = hub.habits.single()

        assertEquals(5, status.targetPerWeek)
        assertEquals(3, status.weekDaysDone)
        assertTrue(status.hasWeeklyTarget)
        assertFalse(status.isWeekGoalMet)
    }

    @Test
    fun correctedDailyTotalUpdatesStreakWeekAndLinkedGoal() = runBlocking {
        val monday = HabitWeekProgress.weekStartMonday(today)
        val tuesday = monday.plusDays(1)
        val habit = task(1, "Oku", LifeItemKind.HABIT, habitTarget = 20, habitWeekTarget = 3)
        val goal = Goal(
            id = 1, title = "Oku", categoryId = 1, startDate = monday, metricTarget = 100, linkedHabitId = 1,
        )
        val mondayLog = HabitCompletion(habitId = habit.id, date = monday, count = 8, amounts = listOf(8))
        val tuesdayLog = HabitCompletion(habitId = habit.id, date = tuesday, count = 20)
        suspend fun snapshot(log: HabitCompletion): Triple<Int, Int, Int> {
            val completions = listOf(log, tuesdayLog)
            val status = GetTodayHubUseCase(
                taskRepository = HubTaskRepository(),
                habitRepository = FakeHabitRepository(listOf(habit), completions),
                personRepository = FakePersonRepository(),
                assetRepository = FakeAssetRepository(),
                journalRepository = FakeJournalRepository(null),
            ).observe(tuesday).first().habits.single()
            val goalProgress = GoalProgressCalculator.progress(goal, completions, today = tuesday)
            return Triple(status.streakDays, status.weekDaysDone, goalProgress.numerator)
        }

        assertEquals(Triple(1, 1, 28), snapshot(mondayLog))
        assertEquals(Triple(2, 2, 40), snapshot(mondayLog.copy(count = 20, amounts = listOf(20))))
    }

    private fun task(
        id: Long,
        title: String,
        kind: LifeItemKind,
        date: LocalDate = today,
        completed: Boolean = false,
        archived: Boolean = false,
        estimatedMinutes: Int? = null,
        habitTarget: Int = 1,
        habitWeekTarget: Int = 0,
    ): Task = Task(
        id = id,
        title = title,
        date = date,
        categoryId = 1L,
        kind = kind,
        isCompleted = completed,
        isArchived = archived,
        estimatedMinutes = estimatedMinutes,
        habitTargetPerDay = habitTarget,
        habitTargetPerWeek = habitWeekTarget,
        hasNotification = kind != LifeItemKind.NOTE,
    )

    private class HubTaskRepository(
        private val todayItems: List<Task> = emptyList(),
        private val overdue: List<Task> = emptyList(),
        private val notes: List<Task> = emptyList(),
        private val contextReminders: List<Task> = emptyList(),
    ) : FakeTaskRepository() {
        override fun getTasksByDate(date: LocalDate): Flow<List<Task>> = flowOf(todayItems)
        override fun getOverdueTasks(before: LocalDate): Flow<List<Task>> = flowOf(overdue)
        override fun observeInboxNotes(): Flow<List<Task>> = flowOf(notes)
        override fun observeContextReminders(): Flow<List<Task>> = flowOf(contextReminders)
    }

    private class FakeHabitRepository(
        private val habits: List<Task> = emptyList(),
        private val completions: List<HabitCompletion> = emptyList(),
    ) : HabitRepository {
        override fun observeActiveHabits(): Flow<List<Task>> = flowOf(habits)
        override suspend fun getActiveHabits(): List<Task> = habits
        override fun observeCompletionsForDate(date: LocalDate): Flow<List<HabitCompletion>> =
            flowOf(completions.filter { it.date == date })

        override suspend fun getCompletionsForDate(date: LocalDate): List<HabitCompletion> =
            completions.filter { it.date == date }

        override suspend fun getCompletion(habitId: Long, date: LocalDate): HabitCompletion? =
            completions.find { (it.habitId == habitId) && (it.date == date) }

        override suspend fun upsertCompletion(completion: HabitCompletion) = Unit
        override suspend fun deleteCompletion(habitId: Long, date: LocalDate) = Unit
        override suspend fun getAllCompletions(): List<HabitCompletion> = completions
        override fun observeAllCompletions(): Flow<List<HabitCompletion>> = flowOf(completions)
        override suspend fun replaceAllCompletions(completions: List<HabitCompletion>) = Unit
    }

    private class FakeJournalRepository(
        private val entry: JournalEntry?,
    ) : JournalRepository {
        override fun observeEntryForDate(date: LocalDate): Flow<JournalEntry?> = flowOf(entry)
        override fun observeRecentEntries(limit: Int): Flow<List<JournalEntry>> =
            flowOf(listOfNotNull(entry))

        override suspend fun getAllEntries(): List<JournalEntry> = listOfNotNull(entry)
        override suspend fun getEntryById(id: Long): JournalEntry? =
            entry?.takeIf { it.id == id }

        override suspend fun getEntryForDate(date: LocalDate): JournalEntry? = entry
        override suspend fun upsertEntry(entry: JournalEntry): Long = entry.id
        override suspend fun deleteEntry(entry: JournalEntry) = Unit
        override suspend fun replaceAllEntries(entries: List<JournalEntry>) = Unit
    }
}
