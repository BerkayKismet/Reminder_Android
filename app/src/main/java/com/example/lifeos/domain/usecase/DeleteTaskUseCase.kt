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
     * tek seferlik için satırı siler. Ensure yeniden yaratmaz.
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

    /** Deletes a single occurrence and returns cancelled notification ids. */
    suspend fun deleteOccurrence(task: Task): List<Long> {
        clearGoalHabitLinkIfNeeded(task)
        taskRepository.deleteTask(task)
        return listOf(task.id)
    }

    /** Deletes the whole repeating series (or single task) and returns cancelled ids. */
    suspend fun deleteCompletely(task: Task): List<Long> {
        clearGoalHabitLinkIfNeeded(task)
        return taskRepository.deleteTaskCompletely(task)
    }

    private suspend fun clearGoalHabitLinkIfNeeded(task: Task) {
        if (task.kind == LifeItemKind.HABIT && task.id > 0L) {
            goalRepository.clearHabitLinks(task.id)
        }
    }
}
