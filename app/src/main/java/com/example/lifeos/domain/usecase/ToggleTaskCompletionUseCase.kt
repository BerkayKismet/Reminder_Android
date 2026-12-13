package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

data class ToggleCompletionResult(
    val task: Task?,
    val isCompleted: Boolean,
    /** Tamamlanmaya çalışırken engelleyen açık görev (uyarı için). */
    val blockingTask: Task? = null,
) {
    val isBlocked: Boolean get() = blockingTask != null
}

class ToggleTaskCompletionUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    /**
     * @param forceBlocked true ise [Task.blockedByTaskId] açık olsa da tamamlar.
     */
    suspend operator fun invoke(
        taskId: Long,
        isCompleted: Boolean,
        forceBlocked: Boolean = false,
    ): ToggleCompletionResult {
        val existing = taskRepository.getTaskById(taskId)
            ?: return ToggleCompletionResult(task = null, isCompleted = isCompleted)

        if (isCompleted && !forceBlocked) {
            val blockerId = existing.blockedByTaskId
            if (blockerId != null) {
                val blocker = taskRepository.getTaskById(blockerId)
                if (blocker != null && !blocker.isCompleted && !blocker.isArchived) {
                    return ToggleCompletionResult(
                        task = existing,
                        isCompleted = false,
                        blockingTask = blocker,
                    )
                }
            }
        }

        val updated = if (existing.subtasks.isEmpty()) {
            existing.copy(isCompleted = isCompleted)
        } else {
            existing.copy(
                isCompleted = isCompleted,
                subtasks = existing.subtasks.map { it.copy(isCompleted = isCompleted) },
            )
        }
        taskRepository.updateTask(updated)
        return ToggleCompletionResult(task = updated, isCompleted = isCompleted)
    }
}
