package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

/** Use case testleri için bellek içi [TaskRepository]. */
open class FakeTaskRepository : TaskRepository {
    override suspend fun <T> withTaskTransaction(block: suspend () -> T): T = block()
    val tasks = mutableListOf<Task>()
    private var nextId = 1L

    override fun getTasksByDate(date: LocalDate): Flow<List<Task>> = emptyFlow()
    override suspend fun getTasksByDateSync(date: LocalDate): List<Task> =
        tasks.filter { (it.date == date) && !it.isSkipped && !it.isInTrash }

    override fun getUpcomingTasks(from: LocalDate, to: LocalDate): Flow<List<Task>> = emptyFlow()
    override fun getOverdueTasks(before: LocalDate): Flow<List<Task>> = emptyFlow()
    override suspend fun getTaskById(id: Long): Task? = tasks.find { it.id == id }
    override suspend fun getTasksBySeriesId(seriesId: Long): List<Task> =
        tasks.filter { it.seriesId == seriesId }

    override suspend fun getSchedulableTasks(from: LocalDate): List<Task> =
        tasks.filter {
            val date = it.date
            it.hasNotification &&
                !it.isInTrash &&
                !it.isCompleted &&
                !it.isArchived &&
                !it.isSkipped &&
                date != null &&
                !date.isBefore(from)
        }

    override suspend fun getAllTasks(): List<Task> = tasks.toList()

    override fun observeActiveTasks(): Flow<List<Task>> =
        flowOf(tasks.filter { !it.isArchived && !it.isSkipped && !it.isInTrash })

    override fun observeTrashedTasks(): Flow<List<Task>> =
        flowOf(tasks.filter { it.isInTrash }.sortedByDescending { it.deletedAt ?: 0L })

    override suspend fun getTrashedTasks(): List<Task> =
        tasks.filter { it.isInTrash }.sortedByDescending { it.deletedAt ?: 0L }

    override fun observeInboxNotes(): Flow<List<Task>> = emptyFlow()

    override fun observeUndatedInbox(): Flow<List<Task>> =
        flowOf(
            tasks.filter {
                UndatedInboxRules.belongsInUndatedInbox(it)
            },
        )

    override suspend fun getUndatedInbox(): List<Task> =
        tasks.filter { UndatedInboxRules.belongsInUndatedInbox(it) }

    override fun observeContextReminders(): Flow<List<Task>> = emptyFlow()

    override suspend fun getSchedulableContextReminders(): List<Task> =
        tasks.filter {
            it.hasContextTrigger &&
                !it.isInTrash &&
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
        tasks.filter {
            (it.kind == com.example.lifeos.domain.model.LifeItemKind.NOTE) &&
                !it.isArchived &&
                !it.isInTrash
        }

    override suspend fun insertTask(task: Task): Task {
        val saved = task.copy(id = if (task.id == 0L) nextId++ else task.id)
        tasks.removeAll { it.id == saved.id }
        tasks += saved
        return saved
    }

    override suspend fun restoreTask(task: Task): Task = insertTask(task)

    override suspend fun restoreFromTrash(taskId: Long): Task? {
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index < 0) return null
        val restored = tasks[index].copy(deletedAt = null)
        tasks[index] = restored
        return restored
    }

    override suspend fun updateTask(task: Task) {
        tasks.removeAll { it.id == task.id }
        tasks += task
    }

    override suspend fun deleteTask(task: Task) {
        val index = tasks.indexOfFirst { it.id == task.id }
        if (index >= 0) {
            tasks[index] = tasks[index].copy(deletedAt = System.currentTimeMillis())
        }
    }

    override suspend fun deleteTaskCompletely(task: Task): List<Long> {
        val seriesId = task.seriesId ?: task.id
        val now = System.currentTimeMillis()
        val ids = mutableListOf<Long>()
        tasks.replaceAll { candidate ->
            val memberSeries = candidate.seriesId ?: candidate.id
            if (memberSeries == seriesId) {
                ids += candidate.id
                candidate.copy(deletedAt = now)
            } else {
                candidate
            }
        }
        if (ids.isEmpty()) {
            deleteTask(task)
            return listOf(task.id)
        }
        return ids
    }

    override suspend fun purgeTask(task: Task): List<Long> {
        val seriesId = task.seriesId
        if (seriesId != null) {
            val ids = tasks.filter { it.seriesId == seriesId && it.isInTrash }.map { it.id }
            tasks.removeAll { it.seriesId == seriesId && it.isInTrash }
            return ids.ifEmpty {
                tasks.removeAll { it.id == task.id }
                listOf(task.id)
            }
        }
        tasks.removeAll { it.id == task.id }
        return listOf(task.id)
    }

    override suspend fun purgeExpiredTrash(nowEpochMillis: Long): Int {
        val before = TrashRules.expireBeforeEpochMillis(nowEpochMillis)
        val expired = tasks.filter { task ->
            val deletedAt = task.deletedAt ?: return@filter false
            deletedAt <= before
        }
        tasks.removeAll { task ->
            val deletedAt = task.deletedAt ?: return@removeAll false
            deletedAt <= before
        }
        return expired.size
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

    override suspend fun nextManualOrder(date: LocalDate?): Int =
        (tasks.asSequence()
            .filter { it.date == date && !it.isInTrash }
            .maxOfOrNull { it.manualOrder } ?: -1) + 1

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
        tasks.filter {
            it.isRepeating && (it.seriesId == it.id) && !it.isInTrash
        }

    override suspend fun hasOccurrence(seriesId: Long, date: LocalDate): Boolean =
        tasks.any { (it.seriesId == seriesId) && (it.date == date) }

    override suspend fun assignSeriesId(taskId: Long, seriesId: Long) {
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index >= 0) {
            tasks[index] = tasks[index].copy(seriesId = seriesId)
        }
    }

    override suspend fun countTasksOn(date: LocalDate): Int =
        tasks.count { it.date == date && !it.isArchived && !it.isSkipped && !it.isInTrash }

    override suspend fun countCompletedOn(date: LocalDate): Int =
        tasks.count {
            it.date == date && !it.isArchived && !it.isSkipped && !it.isInTrash && it.isCompleted
        }

    override suspend fun countTasksBetween(from: LocalDate, to: LocalDate): Int =
        tasks.count { task ->
            val date = task.date ?: return@count false
            !task.isArchived &&
                !task.isSkipped &&
                !task.isInTrash &&
                !date.isBefore(from) &&
                !date.isAfter(to)
        }

    override suspend fun countCompletedBetween(from: LocalDate, to: LocalDate): Int =
        tasks.count { task ->
            val date = task.date ?: return@count false
            task.isCompleted &&
                !task.isArchived &&
                !task.isSkipped &&
                !task.isInTrash &&
                !date.isBefore(from) &&
                !date.isAfter(to)
        }

    override suspend fun getCompletedDates(until: LocalDate): List<LocalDate> =
        tasks
            .asSequence()
            .mapNotNull { task ->
                val date = task.date ?: return@mapNotNull null
                if (task.isCompleted && !task.isArchived && !task.isInTrash && !date.isAfter(until)) {
                    date
                } else {
                    null
                }
            }
            .distinct()
            .sorted()
            .toList()

    override suspend fun getTasksByPersonId(personId: Long): List<Task> =
        tasks.filter { it.personId == personId && !it.isInTrash }

    override suspend fun getTasksByAssetId(assetId: Long): List<Task> =
        tasks.filter { it.assetId == assetId && !it.isInTrash }

    override suspend fun getTasksBySharedListId(sharedListId: Long): List<Task> =
        tasks.filter { it.sharedListId == sharedListId && !it.isInTrash }

    override suspend fun getTasksByProjectId(projectId: Long): List<Task> =
        tasks.filter { it.projectId == projectId && !it.isInTrash }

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
