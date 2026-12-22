package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.model.withHabitPause
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ToggleHabitCompletionUseCaseTest {

    @Test
    fun completesHabitWithoutChangingTaskCompletedFlag() = runBlocking {
        val tasks = FakeTaskRepository()
        val habits = FakeHabitRepository()
        val habit = tasks.insertTask(
            Task(
                title = "Su",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.HABIT,
                habitTargetPerDay = 2,
            ),
        )
        val useCase = ToggleHabitCompletionUseCase(tasks, habits)
        val date = LocalDate.of(2026, 3, 10)

        val result = useCase(habit.id, date)

        assertEquals(habit.id, result.habit?.id)
        assertTrue(result.isDoneForDate)
        assertFalse(tasks.getTaskById(habit.id)!!.isCompleted)
        assertEquals(2, habits.getCompletion(habit.id, date)?.count)
    }

    @Test
    fun pausedDayRejectsCompletionUntilTheHabitResumes() = runBlocking {
        val tasks = FakeTaskRepository()
        val habits = FakeHabitRepository()
        val date = LocalDate.now()
        val habit = tasks.insertTask(
            Task(title = "Reading", date = date, categoryId = 1, kind = LifeItemKind.HABIT)
                .withHabitPause(HabitPause(date, date.plusDays(2)), date),
        )
        val useCase = ToggleHabitCompletionUseCase(tasks, habits)

        assertFalse(useCase(habit.id, date).isDoneForDate)
        assertTrue(runCatching { useCase.editAmount(habit.id, date, HabitAmountEdit.Add(1)) }.isFailure)
        assertNull(habits.getCompletion(habit.id, date))

        tasks.updateTask(habit.withHabitPause(null, date))
        assertTrue(useCase(habit.id, date).isDoneForDate)
    }

    @Test
    fun secondToggleDeletesCompletion() = runBlocking {
        val tasks = FakeTaskRepository()
        val habits = FakeHabitRepository()
        val habit = tasks.insertTask(
            Task(
                title = "Yürü",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.HABIT,
            ),
        )
        val useCase = ToggleHabitCompletionUseCase(tasks, habits)
        val date = LocalDate.of(2026, 3, 10)

        assertTrue(useCase(habit.id, date).isDoneForDate)
        assertFalse(useCase(habit.id, date).isDoneForDate)

        assertNull(habits.getCompletion(habit.id, date))
    }

    @Test
    fun ignoresNonHabitAndArchived() = runBlocking {
        val tasks = FakeTaskRepository()
        val habits = FakeHabitRepository()
        val task = tasks.insertTask(
            Task(
                title = "Normal",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
            ),
        )
        val archived = tasks.insertTask(
            Task(
                title = "Eski alışkanlık",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.HABIT,
                isArchived = true,
            ),
        )
        val useCase = ToggleHabitCompletionUseCase(tasks, habits)
        val date = LocalDate.of(2026, 3, 10)

        assertEquals(LifeItemKind.TASK, useCase(task.id, date).habit?.kind)
        assertTrue(habits.getAllCompletions().isEmpty())
        assertEquals(archived.id, useCase(archived.id, date).habit?.id)
        assertTrue(habits.getAllCompletions().isEmpty())
    }

    @Test
    fun amountsReachTargetAndUndoKeepsPreviousAmount() = runBlocking {
        val tasks = FakeTaskRepository()
        val habits = FakeHabitRepository()
        val date = LocalDate.now()
        val habit = tasks.insertTask(
            Task(title = "Oku", date = date, categoryId = 1, kind = LifeItemKind.HABIT, habitTargetPerDay = 20),
        )
        val useCase = ToggleHabitCompletionUseCase(tasks, habits)

        assertFalse(useCase.editAmount(habit.id, date, HabitAmountEdit.Add(8)).isDoneForDate)
        assertTrue(useCase.editAmount(habit.id, date, HabitAmountEdit.Add(12)).isDoneForDate)
        val complete = checkNotNull(habits.getCompletion(habit.id, date))
        assertEquals(listOf(8, 12), complete.amounts)

        assertFalse(useCase.editAmount(habit.id, date, HabitAmountEdit.UndoLast(complete)).isDoneForDate)
        assertEquals(8, habits.getCompletion(habit.id, date)?.count)

        assertTrue(useCase(habit.id, date).isDoneForDate)
        assertEquals(12, habits.getCompletion(habit.id, date)?.quickAmount)
        assertFalse(useCase(habit.id, date).isDoneForDate)
        assertEquals(listOf(8), habits.getCompletion(habit.id, date)?.amounts)
    }

    @Test
    fun historicalCorrectionRejectsStalePreviewAndCanBeRetried() = runBlocking {
        val tasks = FakeTaskRepository()
        val habits = FakeHabitRepository()
        val date = LocalDate.now().minusMonths(1)
        val habit = tasks.insertTask(
            Task(title = "Oku", date = date, categoryId = 1, kind = LifeItemKind.HABIT, habitTargetPerDay = 20),
        )
        val useCase = ToggleHabitCompletionUseCase(tasks, habits)
        habits.upsertCompletion(HabitCompletion(habitId = habit.id, date = date, count = 8))
        val initial = habits.getCompletion(habit.id, date)

        useCase.editAmount(habit.id, date, HabitAmountEdit.Add(7))
        assertTrue(runCatching {
            useCase.editAmount(habit.id, date, HabitAmountEdit.SetTotal(20, initial))
        }.isFailure)
        val latest = habits.getCompletion(habit.id, date)
        assertEquals(15, latest?.count)
        assertTrue(useCase.editAmount(habit.id, date, HabitAmountEdit.SetTotal(20, latest)).isDoneForDate)
        assertEquals(20, habits.getCompletion(habit.id, date)?.count)
        assertNull(habits.getCompletion(habit.id, LocalDate.now()))
    }

    private class FakeHabitRepository : HabitRepository {
        private val completions = mutableListOf<HabitCompletion>()

        override fun observeActiveHabits(): Flow<List<Task>> = emptyFlow()
        override suspend fun getActiveHabits(): List<Task> = emptyList()
        override fun observeCompletionsForDate(date: LocalDate): Flow<List<HabitCompletion>> =
            emptyFlow()

        override suspend fun getCompletionsForDate(date: LocalDate): List<HabitCompletion> =
            completions.filter { it.date == date }

        override suspend fun getCompletion(habitId: Long, date: LocalDate): HabitCompletion? =
            completions.find { (it.habitId == habitId) && (it.date == date) }

        override suspend fun upsertCompletion(completion: HabitCompletion) {
            completions.removeAll { it.habitId == completion.habitId && it.date == completion.date }
            completions += completion
        }

        override suspend fun deleteCompletion(habitId: Long, date: LocalDate) {
            completions.removeAll { (it.habitId == habitId) && (it.date == date) }
        }

        override suspend fun getAllCompletions(): List<HabitCompletion> = completions.toList()
        override fun observeAllCompletions(): Flow<List<HabitCompletion>> = emptyFlow()
        override suspend fun replaceAllCompletions(completions: List<HabitCompletion>) {
            this.completions.clear()
            this.completions += completions
        }
    }
}
