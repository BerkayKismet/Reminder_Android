package com.example.lifeos.ui

import com.example.lifeos.domain.BulkEditRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.usecase.DeleteTaskUseCase
import com.example.lifeos.domain.usecase.RescheduleTaskDateUseCase
import com.example.lifeos.domain.usecase.ToggleTaskCompletionUseCase
import java.time.LocalDate
import javax.inject.Inject

/** Çoklu seçim üzerindeki toplu yazmalar. */
class BulkTaskWrites @Inject constructor(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val toggleTaskCompletionUseCase: ToggleTaskCompletionUseCase,
    private val rescheduleTaskDateUseCase: RescheduleTaskDateUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val schedule: TaskScheduleCommands,
    private val undoStore: TaskUndoStore,
) {
    suspend fun completeSelected(ids: Set<Long>): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        var blocked: Pair<Task, List<Task>>? = null
        var createdSuccessor = false
        ids.forEach { taskId ->
            val result = toggleTaskCompletionUseCase(taskId, isCompleted = true)
            if (result.isBlocked && (result.task != null)) {
                if (blocked == null) {
                    blocked = result.task to result.blockingTasks
                }
                return@forEach
            }
            schedule.syncCompletionResult(result)
            createdSuccessor = createdSuccessor || result.successor != null
        }
        return TaskWriteOutcome(
            exitSelection = true,
            reloadDates = createdSuccessor,
            refreshStats = true,
            refreshWidget = true,
            blockedCompletion = blocked,
            syncGeofences = true,
        )
    }

    suspend fun setSelectedArchived(ids: Set<Long>, archived: Boolean): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        ids.forEach { id ->
            val task = taskRepository.getTaskById(id) ?: return@forEach
            if (task.isArchived == archived) return@forEach
            taskRepository.updateTaskArchived(id, archived)
            if (archived) {
                schedule.cancel(id)
                schedule.cancelGeofence(id)
            } else if (task.hasNotification && !task.isCompleted) {
                schedule.schedule(task.copy(isArchived = false))
            }
        }
        return TaskWriteOutcome(
            message = if (archived) {
                TaskUserMessage.TasksArchived
            } else {
                TaskUserMessage.TasksUnarchived
            },
            exitSelection = true,
            reloadDates = true,
            refreshStats = true,
            refreshWidget = true,
            syncGeofences = true,
        )
    }

    suspend fun deleteSelected(ids: Set<Long>, knownTasks: List<Task>): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val tasksById = knownTasks.associateBy { it.id }
        val snapshot = mutableListOf<Task>()
        val deletedIds = mutableListOf<Long>()
        ids.forEach { id ->
            val task = tasksById[id] ?: taskRepository.getTaskById(id) ?: return@forEach
            snapshot += task
            deletedIds += deleteTaskUseCase.deleteOccurrence(task)
        }
        undoStore.holdDeleted(snapshot)
        schedule.cancelAll(deletedIds)
        schedule.cancelGeofences(deletedIds)
        return taskDeletedOutcome(count = snapshot.size.coerceAtLeast(1)).copy(exitSelection = true)
    }

    suspend fun rescheduleManyThisEvening(ids: Collection<Long>): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val succeeded = mutableListOf<Task>()
        val failedIds = linkedSetOf<Long>()
        ids.forEach { id ->
            val existing = taskRepository.getTaskById(id)
            if ((existing == null) || !BulkEditRules.canMoveDate(existing)) {
                failedIds += id
                return@forEach
            }
            runCatchingCancellable { rescheduleTaskDateUseCase.toThisEvening(id) }
                .onSuccess { updated ->
                    if (updated != null) {
                        succeeded += updated
                    } else {
                        failedIds += id
                    }
                }
                .onFailure { failedIds += id }
        }
        return bulkMoveOutcome(
            succeeded = succeeded,
            failedIds = failedIds,
            syncAlarms = true,
        )
    }

    suspend fun rescheduleMany(ids: Collection<Long>, targetDate: LocalDate): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val succeeded = mutableListOf<Task>()
        val failedIds = linkedSetOf<Long>()
        ids.forEach { id ->
            val existing = taskRepository.getTaskById(id)
            if ((existing == null) || !BulkEditRules.canMoveDate(existing)) {
                failedIds += id
                return@forEach
            }
            if (existing.date == targetDate) {
                succeeded += existing
                return@forEach
            }
            runCatchingCancellable { rescheduleTaskDateUseCase(id, targetDate) }
                .onSuccess { updated ->
                    if (updated != null) {
                        succeeded += updated
                    } else {
                        failedIds += id
                    }
                }
                .onFailure { failedIds += id }
        }
        return bulkMoveOutcome(
            succeeded = succeeded,
            failedIds = failedIds,
            syncAlarms = true,
        )
    }

    /** T10: seçilenleri alana (kategoriye) taşı. */
    suspend fun moveSelectedToCategory(
        ids: Collection<Long>,
        categoryId: Long,
    ): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val categories = categoryRepository.getAllCategoriesSync()
        if (categories.none { it.id == categoryId }) {
            return TaskWriteOutcome(
                message = TaskUserMessage.BulkEditFailed,
                retainSelectionIds = ids.toSet(),
            )
        }
        val succeeded = mutableListOf<Task>()
        val failedIds = linkedSetOf<Long>()
        ids.forEach { id ->
            val existing = taskRepository.getTaskById(id)
            if ((existing == null) || !BulkEditRules.canMoveCategory(existing)) {
                failedIds += id
                return@forEach
            }
            if (existing.categoryId == categoryId) {
                succeeded += existing
                return@forEach
            }
            runCatchingCancellable {
                taskRepository.updateTask(existing.copy(categoryId = categoryId))
                existing.copy(categoryId = categoryId)
            }
                .onSuccess { succeeded += it }
                .onFailure { failedIds += id }
        }
        return bulkMoveOutcome(
            succeeded = succeeded,
            failedIds = failedIds,
            syncAlarms = false,
        )
    }

    /** T10: seçilenleri projeye taşı; [projectId] null ise bağı kaldırır. */
    suspend fun moveSelectedToProject(
        ids: Collection<Long>,
        projectId: Long?,
    ): TaskWriteOutcome {
        if (ids.isEmpty()) return TaskWriteOutcome()
        val succeeded = mutableListOf<Task>()
        val failedIds = linkedSetOf<Long>()
        ids.forEach { id ->
            val existing = taskRepository.getTaskById(id)
            if ((existing == null) || !BulkEditRules.canMoveProject(existing)) {
                failedIds += id
                return@forEach
            }
            if (existing.projectId == projectId) {
                succeeded += existing
                return@forEach
            }
            runCatchingCancellable {
                taskRepository.updateTask(existing.copy(projectId = projectId))
                existing.copy(projectId = projectId)
            }
                .onSuccess { succeeded += it }
                .onFailure { failedIds += id }
        }
        return bulkMoveOutcome(
            succeeded = succeeded,
            failedIds = failedIds,
            syncAlarms = false,
        )
    }

    private fun bulkMoveOutcome(
        succeeded: List<Task>,
        failedIds: Set<Long>,
        syncAlarms: Boolean,
    ): TaskWriteOutcome {
        val result = BulkEditRules.BatchResult(
            succeededIds = succeeded.map { it.id }.toSet(),
            failedIds = failedIds,
        )
        if (result.isEmpty) return TaskWriteOutcome()
        if (syncAlarms && succeeded.isNotEmpty()) {
            schedule.resyncAfterReschedule(succeeded)
        }
        val message = when {
            result.hasFailure && result.hasSuccess -> TaskUserMessage.BulkEditPartial(
                succeededCount = result.succeededIds.size,
                failedCount = result.failedIds.size,
            )
            result.hasFailure -> TaskUserMessage.BulkEditFailed
            else -> TaskUserMessage.BulkEditMoved(result.succeededIds.size)
        }
        return when (val selection = BulkEditRules.selectionAfterBatch(result)) {
            BulkEditRules.SelectionAfterBatch.Unchanged -> TaskWriteOutcome(message = message)
            BulkEditRules.SelectionAfterBatch.Exit -> TaskWriteOutcome(
                message = message,
                exitSelection = true,
                reloadDates = true,
                refreshStats = true,
                refreshWidget = true,
                syncGeofences = syncAlarms,
            )
            is BulkEditRules.SelectionAfterBatch.Retain -> TaskWriteOutcome(
                message = message,
                retainSelectionIds = selection.ids,
                reloadDates = result.hasSuccess,
                refreshStats = result.hasSuccess,
                refreshWidget = result.hasSuccess,
                syncGeofences = syncAlarms && result.hasSuccess,
            )
        }
    }
}
