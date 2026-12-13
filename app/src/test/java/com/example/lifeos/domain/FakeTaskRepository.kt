package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.time.LocalDate

/** Use case testleri için bellek içi [TaskRepository]. */
open class FakeTaskRepository : TaskRepository {
    val tasks = mutableListOf<Task>()
    private var nextId = 1L

    override fun getTasksByDate(date: LocalDate): Flow<List<Task>> = emptyFlow()
    override suspend fun getTasksByDateSync(date: LocalDate): List<Task> =
        tasks.filter { (it.date == date) && !it.isSkipped }

    override fun getUpcomingTasks(from: LocalDate, to: LocalDate): Flow<List<Task>> = emptyFlow()
    override fun getOverdueTasks(before: LocalDate): Flow<List<Task>> = emptyFlow()
    override suspend fun getTaskById(id: Long): Task? = tasks.find { it.id == id }
    override suspend fun getTasksBySeriesId(seriesId: Long): List<Task> =
        tasks.filter { it.seriesId == seriesId }

    override suspend fun getSchedulableTasks(from: LocalDate): List<Task> = emptyList()
    override suspend fun getAllTasks(): List<Task> = tasks.toList()

    override fun observeActiveTasks(): Flow<List<Task>> = emptyFlow()

    override fun observeInboxNotes(): Flow<List<Task>> = emptyFlow()

    override fun observeContextReminders(): Flow<List<Task>> = emptyFlow()

    override suspend fun getSchedulableContextReminders(): List<Task> =
        tasks.filter {
            it.hasContextTrigger &&
                (it.kind == com.example.lifeos.domain.model.LifeItemKind.REMINDER) &&
                !it.isCompleted &&
                !it.isArchived &&
                (
                    (
                        it.hasLocationContextTrigger &&
                            (it.latitude != null) &&
                            (it.longitude != null)
                    ) ||
                        (
                            (it.contextTrigger ==
                                com.example.lifeos.domain.model.ContextTriggerType.WIFI) &&
                                !it.wifiSsid.isNullOrBlank()
                        )
                )
        }

    override suspend fun getInboxNotes(): List<Task> =
        tasks.filter { (it.kind == com.example.lifeos.domain.model.LifeItemKind.NOTE) && !it.isArchived }

    override suspend fun insertTask(task: Task): Task {
        val saved = task.copy(id = if (task.id == 0L) nextId++ else task.id)
        tasks.removeAll { it.id == saved.id }
        tasks += saved
        return saved
    }

    override suspend fun restoreTask(task: Task): Task = insertTask(task)

    override suspend fun updateTask(task: Task) {
        tasks.removeAll { it.id == task.id }
        tasks += task
    }

    override suspend fun deleteTask(task: Task) {
        tasks.removeAll { it.id == task.id }
    }

    override suspend fun deleteTaskCompletely(task: Task): List<Long> {
        val seriesId = task.seriesId ?: task.id
        val ids = tasks.asSequence()
            .filter { (it.seriesId ?: it.id) == seriesId }
            .map { it.id }
            .toList()
        tasks.removeAll { (it.seriesId ?: it.id) == seriesId }
        return ids
    }

    override suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean) = Unit

    override suspend fun updateTaskArchived(id: Long, isArchived: Boolean) {
        val index = tasks.indexOfFirst { it.id == id }
        if (index >= 0) {
            tasks[index] = tasks[index].copy(isArchived = isArchived)
        }
    }

    override suspend fun reorderTasks(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { order, id ->
            val index = tasks.indexOfFirst { it.id == id }
            if (index >= 0) {
                tasks[index] = tasks[index].copy(manualOrder = order)
            }
        }
    }

    override suspend fun nextManualOrder(date: LocalDate): Int =
        (tasks.asSequence().filter { it.date == date }.maxOfOrNull { it.manualOrder } ?: -1) + 1

    override suspend fun replaceAllTasks(tasks: List<Task>) {
        this.tasks.clear()
        this.tasks += tasks
    }

    override suspend fun getTaskDatesInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Set<LocalDate> = emptySet()

    override suspend fun getEventDatesInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Set<LocalDate> = emptySet()

    override suspend fun getRepeatingSeriesAnchors(): List<Task> =
        tasks.filter { it.isRepeating && (it.seriesId == it.id) }

    override suspend fun hasOccurrence(seriesId: Long, date: LocalDate): Boolean =
        tasks.any { (it.seriesId == seriesId) && (it.date == date) }

    override suspend fun assignSeriesId(taskId: Long, seriesId: Long) {
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index >= 0) {
            tasks[index] = tasks[index].copy(seriesId = seriesId)
        }
    }

    override suspend fun countTasksOn(date: LocalDate): Int =
        tasks.count { it.date == date && !it.isArchived && !it.isSkipped }

    override suspend fun countCompletedOn(date: LocalDate): Int =
        tasks.count { it.date == date && !it.isArchived && !it.isSkipped && it.isCompleted }

    override suspend fun countTasksBetween(from: LocalDate, to: LocalDate): Int =
        tasks.count {
            !it.isArchived &&
                !it.isSkipped &&
                !it.date.isBefore(from) &&
                !it.date.isAfter(to)
        }

    override suspend fun countCompletedBetween(from: LocalDate, to: LocalDate): Int =
        tasks.count {
            it.isCompleted &&
                !it.isArchived &&
                !it.isSkipped &&
                !it.date.isBefore(from) &&
                !it.date.isAfter(to)
        }

    override suspend fun getCompletedDates(until: LocalDate): List<LocalDate> =
        tasks
            .asSequence()
            .filter { it.isCompleted && !it.isArchived && !it.date.isAfter(until) }
            .map { it.date }
            .distinct()
            .sorted()
            .toList()

    override suspend fun getTasksByPersonId(personId: Long): List<Task> =
        tasks.filter { it.personId == personId }

    override suspend fun getTasksByAssetId(assetId: Long): List<Task> =
        tasks.filter { it.assetId == assetId }

    override suspend fun getTasksBySharedListId(sharedListId: Long): List<Task> =
        tasks.filter { it.sharedListId == sharedListId }

    override suspend fun getTasksByProjectId(projectId: Long): List<Task> =
        tasks.filter { it.projectId == projectId }

    override suspend fun clearPersonLinks(personId: Long) {
        tasks.replaceAll { task ->
            if (task.personId == personId) task.copy(personId = null) else task
        }
    }

    override suspend fun reassignPersonLinks(fromPersonId: Long, toPersonId: Long) {
        tasks.replaceAll { task ->
            if (task.personId == fromPersonId) task.copy(personId = toPersonId) else task
        }
    }

    override suspend fun clearAssetLinks(assetId: Long) {
        tasks.replaceAll { task ->
            if (task.assetId == assetId) task.copy(assetId = null) else task
        }
    }

    override suspend fun clearSharedListLinks(sharedListId: Long) {
        tasks.replaceAll { task ->
            if (task.sharedListId == sharedListId) task.copy(sharedListId = null) else task
        }
    }

    override suspend fun clearProjectLinks(projectId: Long) {
        tasks.replaceAll { task ->
            if (task.projectId == projectId) task.copy(projectId = null) else task
        }
    }
}
