package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.HabitCompletion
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
