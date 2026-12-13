package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DeleteTaskUseCaseTest {

    @Test
    fun skipOccurrence_marksRepeatingRowSkippedWithoutDeleting() = runBlocking {
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val occurrence = tasks.insertTask(
            Task(
                title = "Seri",
                date = LocalDate.of(2026, 3, 17),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                isRepeating = true,
                seriesId = 10L,
            ),
        )
        val useCase = DeleteTaskUseCase(tasks, goals)

        val cancelled = useCase.skipOccurrence(occurrence)

        assertEquals(listOf(occurrence.id), cancelled)
        val stored = tasks.getTaskById(occurrence.id)!!
        assertTrue(stored.isSkipped)
        assertTrue(tasks.hasOccurrence(10L, occurrence.date))
    }

    @Test
    fun skipOccurrence_thenEnsureDoesNotRematerialize() = runBlocking {
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val anchor = tasks.insertTask(
            Task(
                title = "Seri",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                isRepeating = true,
                repeatType = com.example.lifeos.domain.model.RepeatType.WEEKLY,
                repeatInterval = 1,
            ),
        )
        tasks.assignSeriesId(anchor.id, anchor.id)
        val occurrenceDate = LocalDate.of(2026, 3, 17)
        val occurrence = tasks.insertTask(
            Task(
                title = "Seri",
                date = occurrenceDate,
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                isRepeating = true,
                repeatType = com.example.lifeos.domain.model.RepeatType.WEEKLY,
                repeatInterval = 1,
                seriesId = anchor.id,
            ),
        )
        val delete = DeleteTaskUseCase(tasks, goals)
        delete.skipOccurrence(occurrence)

        val created = EnsureRepeatingTasksUseCase(tasks)(occurrenceDate)

        assertTrue(created.isEmpty())
        assertTrue(tasks.getTaskById(occurrence.id)!!.isSkipped)
        assertTrue(tasks.getTasksByDateSync(occurrenceDate).isEmpty())
    }

    @Test
    fun skipOccurrence_oneOffDeletesRow() = runBlocking {
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val task = tasks.insertTask(
            Task(
                title = "Tek",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
            ),
        )
        val useCase = DeleteTaskUseCase(tasks, goals)

        useCase.skipOccurrence(task)

        assertNull(tasks.getTaskById(task.id))
        assertFalse(tasks.tasks.any { it.id == task.id })
    }

    @Test
    fun deleteOccurrence_removesTaskAndReturnsId() = runBlocking {
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val task = tasks.insertTask(
            Task(
                title = "Tek",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
            ),
        )
        val useCase = DeleteTaskUseCase(tasks, goals)

        val cancelled = useCase.deleteOccurrence(task)

        assertEquals(listOf(task.id), cancelled)
        assertNull(tasks.getTaskById(task.id))
    }

    @Test
    fun deleteCompletely_removesSeries() = runBlocking {
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val anchor = tasks.insertTask(
            Task(
                title = "Seri",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                isRepeating = true,
            ),
        )
        tasks.assignSeriesId(anchor.id, anchor.id)
        val occurrence = tasks.insertTask(
            Task(
                title = "Seri",
                date = LocalDate.of(2026, 3, 17),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                isRepeating = true,
                seriesId = anchor.id,
            ),
        )
        val useCase = DeleteTaskUseCase(tasks, goals)

        val cancelled = useCase.deleteCompletely(tasks.getTaskById(anchor.id)!!)

        assertTrue(cancelled.containsAll(listOf(anchor.id, occurrence.id)))
        assertTrue(tasks.tasks.isEmpty())
    }

    @Test
    fun deleteHabit_clearsGoalHabitLinks() = runBlocking {
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val habit = tasks.insertTask(
            Task(
                title = "Su",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.HABIT,
            ),
        )
        goals.insertGoal(
            Goal(
                title = "Sağlık",
                categoryId = 1L,
                linkedHabitId = habit.id,
            ),
        )
        val useCase = DeleteTaskUseCase(tasks, goals)

        useCase.deleteOccurrence(habit)

        assertNull(goals.getGoalById(1L)?.linkedHabitId)
    }

    private class FakeGoalRepository : GoalRepository {
        private val goals = mutableListOf<Goal>()
        private var nextId = 1L

        override fun observeActiveGoals(): Flow<List<Goal>> = emptyFlow()
        override fun observeAllGoals(): Flow<List<Goal>> = emptyFlow()
        override suspend fun getAllGoals(): List<Goal> = goals.toList()
        override suspend fun getGoalById(id: Long): Goal? = goals.find { it.id == id }
        override suspend fun getGoalsByCategoryId(categoryId: Long): List<Goal> =
            goals.filter { it.categoryId == categoryId }

        override suspend fun insertGoal(goal: Goal): Long {
            val id = if (goal.id == 0L) nextId++ else goal.id
            goals.removeAll { it.id == id }
            goals += goal.copy(id = id)
            return id
        }

        override suspend fun updateGoal(goal: Goal) {
            goals.removeAll { it.id == goal.id }
            goals += goal
        }

        override suspend fun archiveGoal(id: Long, archived: Boolean) {
            val index = goals.indexOfFirst { it.id == id }
            if (index >= 0) goals[index] = goals[index].copy(isArchived = archived)
        }

        override suspend fun deleteGoal(goal: Goal) {
            goals.removeAll { it.id == goal.id }
        }

        override suspend fun replaceAllGoals(goals: List<Goal>) {
            this.goals.clear()
            this.goals += goals
        }

        override suspend fun clearProjectLinks(projectId: Long) {
            goals.replaceAll { goal ->
                if (goal.projectId == projectId) goal.copy(projectId = null) else goal
            }
        }

        override suspend fun clearHabitLinks(habitId: Long) {
            goals.replaceAll { goal ->
                if (goal.linkedHabitId == habitId) goal.copy(linkedHabitId = null) else goal
            }
        }
    }
}
