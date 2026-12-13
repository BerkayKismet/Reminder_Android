package com.example.lifeos.data.repository

import com.example.lifeos.data.local.dao.TaskDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultTaskRepository @Inject constructor(
    private val taskDao: TaskDao,
) : TaskRepository {

    override fun getTasksByDate(date: LocalDate): Flow<List<Task>> =
        taskDao.getTasksByDate(date).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getTasksByDateSync(date: LocalDate): List<Task> =
        taskDao.getTasksByDateSync(date).map { it.toDomain() }

    override fun getUpcomingTasks(from: LocalDate, to: LocalDate): Flow<List<Task>> =
        taskDao.getUpcomingTasks(from, to).map { entities -> entities.map { it.toDomain() } }

    override fun getOverdueTasks(before: LocalDate): Flow<List<Task>> =
        taskDao.getOverdueTasks(before).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getTaskById(id: Long): Task? =
        taskDao.getTaskById(id)?.toDomain()

    override suspend fun getTasksBySeriesId(seriesId: Long): List<Task> =
        taskDao.getTasksBySeriesId(seriesId).map { it.toDomain() }

    override suspend fun getSchedulableTasks(from: LocalDate): List<Task> =
        taskDao.getSchedulableTasks(from).map { it.toDomain() }

    override suspend fun getAllTasks(): List<Task> =
        taskDao.getAllTasks().map { it.toDomain() }

    override fun observeActiveTasks(): Flow<List<Task>> =
        taskDao.observeActiveTasks().map { entities -> entities.map { it.toDomain() } }

    override fun observeInboxNotes(): Flow<List<Task>> =
        taskDao.observeInboxNotes().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getInboxNotes(): List<Task> =
        taskDao.getInboxNotes().map { it.toDomain() }

    override fun observeContextReminders(): Flow<List<Task>> =
        taskDao.observeContextReminders().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getSchedulableContextReminders(): List<Task> =
        taskDao.getSchedulableContextReminders().map { it.toDomain() }

    override suspend fun insertTask(task: Task): Task {
        val id = taskDao.insertTask(task.toEntity())
        if (id == -1L) {
            val seriesId = task.seriesId ?: return task
            return taskDao.getOccurrence(seriesId, task.date)?.toDomain() ?: task
        }
        return task.copy(id = id)
    }

    override suspend fun restoreTask(task: Task): Task {
        taskDao.upsertTask(task.toEntity())
        return task
    }

    override suspend fun updateTask(task: Task) =
        taskDao.updateTask(task.toEntity())

    override suspend fun deleteTask(task: Task) =
        taskDao.deleteTask(task.toEntity())

    override suspend fun deleteTaskCompletely(task: Task): List<Long> {
        val seriesId = task.seriesId ?: task.id
        val ids = taskDao.getTaskIdsBySeriesId(seriesId)
        if (ids.isEmpty()) {
            taskDao.deleteTask(task.toEntity())
            return listOf(task.id)
        }
        taskDao.deleteBySeriesId(seriesId)
        return ids
    }

    override suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean) =
        taskDao.updateTaskCompletion(id, isCompleted)

    override suspend fun updateTaskArchived(id: Long, isArchived: Boolean) =
        taskDao.updateTaskArchived(id, isArchived)

    override suspend fun reorderTasks(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            taskDao.updateManualOrder(id, index)
        }
    }

    override suspend fun nextManualOrder(date: LocalDate): Int =
        taskDao.getMaxManualOrder(date) + 1

    override suspend fun replaceAllTasks(tasks: List<Task>) {
        taskDao.deleteAllTasks()
        if (tasks.isNotEmpty()) {
            taskDao.insertTasks(tasks.map { it.toEntity() })
        }
    }

    override suspend fun getTaskDatesInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Set<LocalDate> = taskDao.getTaskDatesInRange(startDate, endDate).toSet()

    override suspend fun getEventDatesInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Set<LocalDate> = taskDao.getEventDatesInRange(startDate, endDate).toSet()

    override suspend fun getRepeatingSeriesAnchors(): List<Task> =
        taskDao.getRepeatingSeriesAnchors().map { it.toDomain() }

    override suspend fun hasOccurrence(seriesId: Long, date: LocalDate): Boolean =
        taskDao.hasOccurrence(seriesId, date)

    override suspend fun assignSeriesId(taskId: Long, seriesId: Long) {
        taskDao.updateSeriesId(taskId, seriesId)
    }

    override suspend fun countTasksOn(date: LocalDate): Int = taskDao.countTasksOn(date)

    override suspend fun countCompletedOn(date: LocalDate): Int =
        taskDao.countCompletedOn(date)

    override suspend fun countTasksBetween(from: LocalDate, to: LocalDate): Int =
        taskDao.countTasksBetween(from, to)

    override suspend fun countCompletedBetween(from: LocalDate, to: LocalDate): Int =
        taskDao.countCompletedBetween(from, to)

    override suspend fun getCompletedDates(until: LocalDate): List<LocalDate> =
        taskDao.getCompletedDates(until)

    override suspend fun getTasksByPersonId(personId: Long): List<Task> =
        taskDao.getTasksByPersonId(personId).map { it.toDomain() }

    override suspend fun getTasksByAssetId(assetId: Long): List<Task> =
        taskDao.getTasksByAssetId(assetId).map { it.toDomain() }

    override suspend fun getTasksBySharedListId(sharedListId: Long): List<Task> =
        taskDao.getTasksBySharedListId(sharedListId).map { it.toDomain() }

    override suspend fun getTasksByProjectId(projectId: Long): List<Task> =
        taskDao.getTasksByProjectId(projectId).map { it.toDomain() }

    override suspend fun clearPersonLinks(personId: Long) =
        taskDao.clearPersonLinks(personId)

    override suspend fun reassignPersonLinks(fromPersonId: Long, toPersonId: Long) =
        taskDao.reassignPersonLinks(fromPersonId, toPersonId)

    override suspend fun clearAssetLinks(assetId: Long) =
        taskDao.clearAssetLinks(assetId)

    override suspend fun clearSharedListLinks(sharedListId: Long) =
        taskDao.clearSharedListLinks(sharedListId)

    override suspend fun clearProjectLinks(projectId: Long) =
        taskDao.clearProjectLinks(projectId)
}
