package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.TrashRules
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
        assertFalse(stored.isInTrash)
        assertTrue(tasks.hasOccurrence(10L, requireNotNull(occurrence.date)))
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
    fun skipOccurrence_oneOffMovesToTrash() = runBlocking {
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

        val stored = tasks.getTaskById(task.id)!!
        assertTrue(stored.isInTrash)
        assertTrue(tasks.getTasksByDateSync(requireNotNull(task.date)).isEmpty())
    }

    @Test
    fun deleteOccurrence_softDeletesAndKeepsSubtasks() = runBlocking {
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val task = tasks.insertTask(
            Task(
                title = "Tek",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                subtasks = listOf(SubTask(title = "Adım")),
            ),
        )
        val useCase = DeleteTaskUseCase(tasks, goals)

        val cancelled = useCase.deleteOccurrence(task)

        assertEquals(listOf(task.id), cancelled)
        val trashed = tasks.getTaskById(task.id)!!
        assertTrue(trashed.isInTrash)
        assertEquals(1, trashed.subtasks.size)
        assertTrue(tasks.getTasksByDateSync(requireNotNull(task.date)).isEmpty())
    }

    @Test
    fun restoreFromTrash_clearsDeletedAtAndKeepsSubtasks() = runBlocking {
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val task = tasks.insertTask(
            Task(
                title = "Tek",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                subtasks = listOf(SubTask(title = "Adım")),
            ),
        )
        val useCase = DeleteTaskUseCase(tasks, goals)
        useCase.deleteOccurrence(task)

        val restored = useCase.restoreFromTrash(task.id)!!

        assertFalse(restored.isInTrash)
        assertEquals(1, restored.subtasks.size)
        assertEquals(1, tasks.getTasksByDateSync(requireNotNull(task.date)).size)
    }

    @Test
    fun deleteCompletely_softDeletesSeries() = runBlocking {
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
        assertTrue(tasks.tasks.all { it.isInTrash })
        assertEquals(2, tasks.getTrashedTasks().size)
    }

    @Test
    fun purgeFromTrash_hardDeletesAndClearsGoalHabitLinks() = runBlocking {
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
        assertNotNull(goals.getGoalById(1L)?.linkedHabitId)

        useCase.purgeFromTrash(tasks.getTaskById(habit.id)!!)

        assertNull(tasks.getTaskById(habit.id))
        assertNull(goals.getGoalById(1L)?.linkedHabitId)
    }

    @Test
    fun purgeExpired_removesOnlyOldTrash() = runBlocking {
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val old = tasks.insertTask(
            Task(
                title = "Eski",
                date = LocalDate.of(2026, 1, 1),
                categoryId = 1L,
                deletedAt = 1_000L,
            ),
        )
        val recent = tasks.insertTask(
            Task(
                title = "Yeni",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                deletedAt = System.currentTimeMillis(),
            ),
        )
        val useCase = DeleteTaskUseCase(tasks, goals)
        val now = 1_000L + TrashRules.retentionMillis() + 1L

        val purged = useCase.purgeExpired(now)

        assertEquals(1, purged)
        assertNull(tasks.getTaskById(old.id))
        assertNotNull(tasks.getTaskById(recent.id))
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

        override suspend fun updateGoal(goal: Goal, expected: Goal?) {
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
