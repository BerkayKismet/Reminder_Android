package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AddTaskUseCaseTest {

    @Test
    fun nonRepeatingInsertsSingleTaskAndSkipsOccurrences() = runBlocking {
        val repository = FakeTaskRepository()
        val useCase = AddTaskUseCase(
            taskRepository = repository,
            ensureRepeatingTasks = EnsureRepeatingTasksUseCase(repository)
        )

        val result = useCase(
            AddTaskParams(
                title = "Buy milk",
                description = "2L",
                date = LocalDate.of(2026, 3, 10),
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.DAILY,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                categoryId = 1L,
                isStarred = true,
                placeKey = "work",
                placeLabel = "Ofis",
                latitude = 41.1,
                subtasks = listOf(
                    SubTask(id = "1", title = "  store  "),
                    SubTask(id = "2", title = "   ")
                )
            )
        )

        assertEquals(1, repository.inserted.size)
        assertEquals("Buy milk", result.primary.title)
        assertEquals("work", result.primary.placeKey)
        assertEquals("Ofis", result.primary.placeLabel)
        assertNull(result.primary.latitude)
        assertEquals(RepeatType.NONE, result.primary.repeatType)
        assertEquals(listOf(SubTask(id = "1", title = "store")), result.primary.subtasks)
        assertEquals(0, result.primary.manualOrder)
        assertTrue(result.occurrences.isEmpty())
        assertEquals(1, result.tasksToSchedule.size)
    }

    @Test
    fun undatedTitleOnly_skipsNotificationAndKeepsNullDate() = runBlocking {
        val repository = FakeTaskRepository()
        val useCase = AddTaskUseCase(repository, EnsureRepeatingTasksUseCase(repository))

        val result = useCase(
            AddTaskParams(
                title = "Fikir",
                description = "",
                date = null,
                isRepeating = true,
                repeatInterval = 1,
                repeatType = RepeatType.DAILY,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                categoryId = 1L,
            ),
        )

        assertNull(result.primary.date)
        assertFalse(result.primary.hasNotification)
        assertFalse(result.primary.isRepeating)
        assertTrue(result.tasksToSchedule.isEmpty())
    }

    @Test
    fun nonRepeatingAssignsNextManualOrderAfterExistingTasks() = runBlocking {
        val repository = FakeTaskRepository()
        repository.insertTask(
            Task(
                title = "Existing",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                manualOrder = 4,
            )
        )
        val useCase = AddTaskUseCase(
            taskRepository = repository,
            ensureRepeatingTasks = EnsureRepeatingTasksUseCase(repository)
        )

        val result = useCase(
            AddTaskParams(
                title = "New task",
                description = "",
                date = LocalDate.of(2026, 3, 10),
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.NONE,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = false,
                remindBeforeOffsets = listOf(0),
                categoryId = 1L,
            )
        )

        assertEquals(5, result.primary.manualOrder)
    }

    @Test
    fun repeatingAssignsSeriesAndMaterializesUpcoming() = runBlocking {
        val repository = FakeTaskRepository()
        val useCase = AddTaskUseCase(
            taskRepository = repository,
            ensureRepeatingTasks = EnsureRepeatingTasksUseCase(repository)
        )
        val start = LocalDate.of(2026, 1, 1)

        val result = useCase(
            AddTaskParams(
                title = "Daily standup",
                description = "",
                date = start,
                isRepeating = true,
                repeatInterval = 1,
                repeatType = RepeatType.DAILY,
                notificationTime = LocalTime.of(10, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(5),
                categoryId = 2L,
                isStarred = false
            )
        )

        assertEquals(result.primary.id, result.primary.seriesId)
        assertTrue(result.occurrences.isNotEmpty())
        assertTrue(result.occurrences.all { it.seriesId == result.primary.id })
        assertFalse(result.occurrences.any { it.date == start })
        assertTrue(result.tasksToSchedule.size > 1)
    }

    @Test
    fun repeating_materializeFailureStillReturnsPrimary() = runBlocking {
        val repository = object : FakeTaskRepository() {
            override suspend fun insertTask(task: Task): Task {
                if (inserted.isNotEmpty() && task.id == 0L) {
                    error("materialize failed")
                }
                return super.insertTask(task)
            }
        }
        val useCase = AddTaskUseCase(
            taskRepository = repository,
            ensureRepeatingTasks = EnsureRepeatingTasksUseCase(repository),
        )

        val result = useCase(
            AddTaskParams(
                title = "Haftalık",
                description = "",
                date = LocalDate.of(2026, 1, 1),
                isRepeating = true,
                repeatInterval = 1,
                repeatType = RepeatType.WEEKLY,
                notificationTime = LocalTime.of(10, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                categoryId = 1L,
            ),
        )

        assertEquals("Haftalık", result.primary.title)
        assertEquals(result.primary.id, result.primary.seriesId)
        assertTrue(result.occurrences.isEmpty())
        assertEquals(1, repository.inserted.size)
    }

    private open class FakeTaskRepository : TaskRepository {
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
        override suspend fun nextManualOrder(date: LocalDate?): Int =
            (inserted.filter { it.date == date }.maxOfOrNull { it.manualOrder } ?: -1) + 1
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
