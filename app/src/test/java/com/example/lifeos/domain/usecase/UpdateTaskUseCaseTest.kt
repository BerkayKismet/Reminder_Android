package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class UpdateTaskUseCaseTest {

    @Test
    fun enablingRepeatAssignsSeriesAndMaterializesUpcoming() = runBlocking {
        val repository = FakeTaskRepository()
        val existing = repository.insertTask(
            Task(
                title = "One-off",
                placeKey = "work",
                placeLabel = "Ofis",
                date = LocalDate.of(2026, 1, 1),
                categoryId = 1L,
                isRepeating = false,
                repeatType = RepeatType.NONE,
            )
        )
        val useCase = UpdateTaskUseCase(
            taskRepository = repository,
            ensureRepeatingTasks = EnsureRepeatingTasksUseCase(repository),
        )

        val result = useCase(
            UpdateTaskParams(
                existing = existing,
                title = "Daily standup",
                description = "",
                isRepeating = true,
                repeatInterval = 1,
                repeatType = RepeatType.DAILY,
                notificationTime = LocalTime.of(10, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                categoryId = 1L,
            )
        )

        assertEquals(existing.placeKey, result.task.placeKey)
        assertEquals(existing.placeLabel, result.task.placeLabel)
        assertEquals(existing.id, result.task.seriesId)
        assertTrue(result.task.isRepeating)
        assertTrue(result.newOccurrences.isNotEmpty())
        assertTrue(result.tasksToSchedule.size > 1)
    }

    @Test
    fun nonRepeatingUpdateDoesNotCreateOccurrences() = runBlocking {
        val repository = FakeTaskRepository()
        val existing = repository.insertTask(
            Task(
                title = "Note",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                subtasks = listOf(SubTask(id = "1", title = "a")),
            )
        )
        val useCase = UpdateTaskUseCase(
            taskRepository = repository,
            ensureRepeatingTasks = EnsureRepeatingTasksUseCase(repository),
        )

        val result = useCase(
            UpdateTaskParams(
                existing = existing,
                title = "Note updated",
                description = "desc",
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.NONE,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = false,
                remindBeforeOffsets = listOf(0),
                categoryId = 1L,
                subtasks = listOf(SubTask(id = "1", title = " a ")),
            )
        )

        assertEquals("Note updated", result.task.title)
        assertEquals(listOf(SubTask(id = "1", title = "a")), result.task.subtasks)
        assertTrue(result.newOccurrences.isEmpty())
        assertTrue(result.tasksToSchedule.isEmpty())
    }

    private class FakeTaskRepository : TaskRepository {
        override suspend fun <T> withTaskTransaction(block: suspend () -> T): T = block()
        val inserted = mutableListOf<Task>()
        private var nextId = 1L

        override fun getTasksByDate(date: LocalDate): Flow<List<Task>> = emptyFlow()
        override suspend fun getTasksByDateSync(date: LocalDate): List<Task> = emptyList()
        override fun getUpcomingTasks(from: LocalDate, to: LocalDate): Flow<List<Task>> = emptyFlow()
        override fun getOverdueTasks(before: LocalDate): Flow<List<Task>> = emptyFlow()
        override suspend fun getTaskById(id: Long): Task? = inserted.find { it.id == id }
        override suspend fun getTasksBySeriesId(seriesId: Long): List<Task> =
            inserted.filter { it.seriesId == seriesId }
        override suspend fun getSchedulableTasks(from: LocalDate): List<Task> = emptyList()
        override suspend fun getAllTasks(): List<Task> = inserted.toList()
        override fun observeActiveTasks(): Flow<List<Task>> = emptyFlow()
        override fun observeTrashedTasks(): Flow<List<Task>> = emptyFlow()
        override suspend fun getTrashedTasks(): List<Task> = emptyList()
        override fun observeInboxNotes(): Flow<List<Task>> = emptyFlow()

    override fun observeUndatedInbox(): Flow<List<Task>> = emptyFlow()

    override suspend fun getUndatedInbox(): List<Task> = emptyList()
        override fun observeContextReminders(): Flow<List<Task>> = emptyFlow()
        override suspend fun getSchedulableContextReminders(): List<Task> = emptyList()
        override suspend fun getInboxNotes(): List<Task> = emptyList()

        override suspend fun insertTask(task: Task): Task {
            val saved = task.copy(id = if (task.id == 0L) nextId++ else task.id)
            inserted.removeAll { it.id == saved.id }
            inserted += saved
            return saved
        }

        override suspend fun restoreTask(task: Task): Task = insertTask(task)
        override suspend fun restoreFromTrash(taskId: Long): Task? = null

        override suspend fun updateTask(task: Task) {
            inserted.removeAll { it.id == task.id }
            inserted += task
        }

        override suspend fun deleteTask(task: Task) {
            inserted.removeAll { it.id == task.id }
        }

        override suspend fun deleteTaskCompletely(task: Task): List<Long> {
            val seriesId = task.seriesId ?: task.id
            val ids = inserted.filter { (it.seriesId ?: it.id) == seriesId }.map { it.id }
            inserted.removeAll { (it.seriesId ?: it.id) == seriesId }
            return ids
        }

        override suspend fun purgeTask(task: Task): List<Long> = deleteTaskCompletely(task)
        override suspend fun purgeExpiredTrash(nowEpochMillis: Long): Int = 0

        override suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean) = Unit
        override suspend fun updateTaskArchived(id: Long, isArchived: Boolean) = Unit
        override suspend fun reorderTasks(orderedIds: List<Long>) = Unit
        override suspend fun nextManualOrder(date: LocalDate?): Int = 0
        override suspend fun replaceAllTasks(tasks: List<Task>) {
            inserted.clear()
            inserted += tasks
        }

        override suspend fun getTaskDatesInRange(
            startDate: LocalDate,
            endDate: LocalDate
        ): Set<LocalDate> = emptySet()

        override suspend fun getEventDatesInRange(
            startDate: LocalDate,
            endDate: LocalDate
        ): Set<LocalDate> = emptySet()

        override suspend fun getRepeatingSeriesAnchors(): List<Task> =
            inserted.filter { it.isRepeating && it.seriesId == it.id }

        override suspend fun hasOccurrence(seriesId: Long, date: LocalDate): Boolean =
            inserted.any { it.seriesId == seriesId && it.date == date }

        override suspend fun assignSeriesId(taskId: Long, seriesId: Long) {
            val index = inserted.indexOfFirst { it.id == taskId }
            if (index >= 0) {
                inserted[index] = inserted[index].copy(seriesId = seriesId)
            }
        }

        override suspend fun countTasksOn(date: LocalDate): Int = 0
        override suspend fun countCompletedOn(date: LocalDate): Int = 0
        override suspend fun countTasksBetween(from: LocalDate, to: LocalDate): Int = 0
        override suspend fun countCompletedBetween(from: LocalDate, to: LocalDate): Int = 0
        override suspend fun getCompletedDates(until: LocalDate): List<LocalDate> = emptyList()
        override suspend fun getTasksByPersonId(personId: Long): List<Task> = emptyList()
        override suspend fun getTasksByAssetId(assetId: Long): List<Task> = emptyList()
        override suspend fun getTasksBySharedListId(sharedListId: Long): List<Task> = emptyList()
        override suspend fun getTasksByProjectId(projectId: Long): List<Task> = emptyList()
        override suspend fun clearPersonLinks(personId: Long) = Unit
        override suspend fun reassignPersonLinks(fromPersonId: Long, toPersonId: Long) = Unit
        override suspend fun clearAssetLinks(assetId: Long) = Unit
        override suspend fun clearSharedListLinks(sharedListId: Long) = Unit
        override suspend fun clearProjectLinks(projectId: Long) = Unit
    }
}
