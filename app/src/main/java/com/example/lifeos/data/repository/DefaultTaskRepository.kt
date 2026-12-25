package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.TrashRules
import com.example.lifeos.domain.eventLastDate
import com.example.lifeos.domain.eventFirstDate
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.RecordText
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.recordTextChange
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.TopicHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultTaskRepository @Inject constructor(
    private val database: TaskDatabase,
) : TaskRepository, TopicHistoryRepository {
    private val taskDao = database.taskDao()

    override suspend fun <T> withTaskTransaction(block: suspend () -> T): T =
        database.withTransaction(block)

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

    override fun observeTopicRecords(kind: NoteLinkKind, id: Long): Flow<List<Task>> =
        taskDao.observeTopicRecords(kind.name, id).map { entities -> entities.map { it.toDomain() } }

    override fun observeTrashedTasks(): Flow<List<Task>> =
        taskDao.observeTrashedTasks().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getTrashedTasks(): List<Task> =
        taskDao.getTrashedTasks().map { it.toDomain() }

    override fun observeInboxNotes(): Flow<List<Task>> =
        taskDao.observeInboxNotes().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getInboxNotes(): List<Task> =
        taskDao.getInboxNotes().map { it.toDomain() }

    override fun observeUndatedInbox(): Flow<List<Task>> =
        taskDao.observeUndatedInbox().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getUndatedInbox(): List<Task> =
        taskDao.getUndatedInbox().map { it.toDomain() }

    override fun observeContextReminders(): Flow<List<Task>> =
        taskDao.observeContextReminders().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getSchedulableContextReminders(): List<Task> =
        taskDao.getSchedulableContextReminders().map { it.toDomain() }

    override suspend fun insertTask(task: Task): Task {
        val id = taskDao.insertTask(task.toEntity())
        if (id == -1L) {
            val seriesId = task.seriesId ?: return task
            val date = task.date ?: return task
            return taskDao.getOccurrence(seriesId, date)?.toDomain() ?: task
        }
        return task.copy(id = id)
    }

    override suspend fun restoreTask(task: Task): Task {
        taskDao.upsertTask(task.toEntity())
        return task
    }

    override suspend fun restoreFromTrash(taskId: Long): Task? = database.withTransaction {
        val existing = taskDao.getTaskById(taskId) ?: return@withTransaction null
        if (existing.deletedAt == null) return@withTransaction existing.toDomain()
        existing.seriesId?.let { seriesId ->
            val anchor = taskDao.getTaskById(seriesId)?.toDomain()
            if (anchor?.repeatOptions?.scheduleOrigin != null && anchor.isInTrash) {
                taskDao.updateDeletedAt(seriesId, null)
            }
        }
        taskDao.updateDeletedAt(taskId, null)
        taskDao.getTaskById(taskId)?.toDomain()
    }

    override suspend fun updateTask(task: Task) {
        if (task.kind != LifeItemKind.NOTE) {
            taskDao.updateTask(task.copy(textRevisions = emptyList()).toEntity())
            return
        }
        database.withTransaction {
            val stored = taskDao.getTaskById(task.id)?.takeIf { it.kind == LifeItemKind.NOTE }
            val revisions = stored?.let {
                it.toDomain().textRevisions.recordTextChange(
                    previous = RecordText(it.description, it.title),
                    next = RecordText(task.description, task.title),
                    replacedAt = System.currentTimeMillis(),
                )
            }.orEmpty()
            taskDao.updateTask(task.copy(textRevisions = revisions).toEntity())
        }
    }

    override suspend fun deleteTask(task: Task) {
        val deletedAt = System.currentTimeMillis()
        taskDao.updateDeletedAt(task.id, deletedAt)
    }

    override suspend fun deleteTaskCompletely(task: Task): List<Long> {
        val seriesId = task.seriesId ?: task.id
        val ids = taskDao.getTaskIdsBySeriesId(seriesId)
        val deletedAt = System.currentTimeMillis()
        if (ids.isEmpty()) {
            taskDao.updateDeletedAt(task.id, deletedAt)
            return listOf(task.id)
        }
        taskDao.updateDeletedAtBySeriesId(seriesId, deletedAt)
        return ids
    }

    override suspend fun purgeTask(task: Task): List<Long> {
        val seriesId = task.seriesId
        if (seriesId != null) {
            val members = taskDao.getTasksBySeriesId(seriesId)
            val trashedIds = members.filter { it.deletedAt != null }.map { it.id }
            if (trashedIds.isEmpty()) {
                taskDao.deleteTask(task.toEntity())
                return listOf(task.id)
            }
            members.filter { it.deletedAt != null }.forEach { taskDao.deleteTask(it) }
            return trashedIds
        }
        taskDao.deleteTask(task.toEntity())
        return listOf(task.id)
    }

    override suspend fun discardGeneratedSuccessor(task: Task): Boolean =
        taskDao.deleteUnattachedTask(task.id) == 1

    override suspend fun purgeExpiredTrash(nowEpochMillis: Long): Int =
        taskDao.purgeExpiredTrash(TrashRules.expireBeforeEpochMillis(nowEpochMillis))

    override suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean) =
        taskDao.updateTaskCompletion(id, isCompleted)

    override suspend fun updateTaskArchived(id: Long, isArchived: Boolean) =
        taskDao.updateTaskArchived(id, isArchived)

    override suspend fun reorderTasks(orderedIds: List<Long>) = database.withTransaction {
        orderedIds.forEachIndexed { index, id ->
            taskDao.updateManualOrder(id, index)
        }
    }

    override suspend fun nextManualOrder(date: LocalDate?): Int =
        if (date == null) {
            taskDao.getMaxManualOrderUndated() + 1
        } else {
            taskDao.getMaxManualOrder(date) + 1
        }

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
    ): Set<LocalDate> = buildSet {
        taskDao.getEventsStartingBy(startDate.minusDays(2), endDate.plusDays(2)).forEach { entity ->
            val task = entity.toDomain()
            val first = task.eventFirstDate() ?: return@forEach
            val last = task.eventLastDate() ?: return@forEach
            var day = maxOf(first, startDate)
            val end = minOf(last, endDate)
            while (day <= end) {
                add(day)
                day = day.plusDays(1)
            }
        }
    }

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
