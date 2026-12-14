package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

class DeleteTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val goalRepository: GoalRepository,
) {
    /**
     * Bu seferi atla: tekrarlayan occurrence için tombstone ([Task.isSkipped]),
     * tek seferlik için çöpe taşır. Ensure yeniden yaratmaz.
     */
    suspend fun skipOccurrence(task: Task): List<Long> {
        val inSeries = task.seriesId != null || task.isRepeating
        if (!inSeries) {
            return deleteOccurrence(task)
        }
        if (task.isSkipped) return listOf(task.id)
        taskRepository.updateTask(task.copy(isSkipped = true))
        return listOf(task.id)
    }

    /** Soft-delete a single occurrence; returns cancelled notification ids. */
    suspend fun deleteOccurrence(task: Task): List<Long> {
        taskRepository.deleteTask(task)
        return listOf(task.id)
    }

    /** Soft-deletes the whole repeating series (or single task). */
    suspend fun deleteCompletely(task: Task): List<Long> =
        taskRepository.deleteTaskCompletely(task)

    /** Clears trash flag; returns restored task or null. */
    suspend fun restoreFromTrash(taskId: Long): Task? =
        taskRepository.restoreFromTrash(taskId)

    /** Permanently deletes a trashed task (and trashed series peers). */
    suspend fun purgeFromTrash(task: Task): List<Long> {
        clearGoalHabitLinkIfNeeded(task)
        return taskRepository.purgeTask(task)
    }

    /** Hard-deletes trash older than retention. */
    suspend fun purgeExpired(nowEpochMillis: Long = System.currentTimeMillis()): Int =
        taskRepository.purgeExpiredTrash(nowEpochMillis)

    private suspend fun clearGoalHabitLinkIfNeeded(task: Task) {
        if (task.kind == LifeItemKind.HABIT && task.id > 0L) {
            goalRepository.clearHabitLinks(task.id)
        }
    }
}
