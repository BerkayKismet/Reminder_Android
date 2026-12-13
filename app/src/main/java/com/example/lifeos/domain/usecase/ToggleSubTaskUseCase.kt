package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

data class ToggleSubTaskResult(
    val task: Task?,
    /** Parent would complete but is blocked by this open task. */
    val blockingTask: Task? = null,
) {
    val isBlocked: Boolean get() = blockingTask != null
}

class ToggleSubTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository
) {
    suspend operator fun invoke(taskId: Long, subTaskId: String, isCompleted: Boolean): ToggleSubTaskResult {
        val task = taskRepository.getTaskById(taskId) ?: return ToggleSubTaskResult(null)
        val updatedSubtasks = task.subtasks.map { subtask ->
            if (subtask.id == subTaskId) subtask.copy(isCompleted = isCompleted) else subtask
        }
        val allDone = updatedSubtasks.isNotEmpty() && updatedSubtasks.all { it.isCompleted }
        if (allDone) {
            val blockerId = task.blockedByTaskId
            if (blockerId != null) {
                val blocker = taskRepository.getTaskById(blockerId)
                if (blocker != null && !blocker.isCompleted && !blocker.isArchived) {
                    val updated = task.copy(
                        subtasks = updatedSubtasks,
                        isCompleted = false,
                    )
                    taskRepository.updateTask(updated)
                    return ToggleSubTaskResult(task = updated, blockingTask = blocker)
                }
            }
        }
        val updated = task.copy(
            subtasks = updatedSubtasks,
            isCompleted = allDone,
        )
        taskRepository.updateTask(updated)
        return ToggleSubTaskResult(updated)
    }
}
