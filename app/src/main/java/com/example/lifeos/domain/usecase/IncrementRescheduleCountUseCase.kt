package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/** Bildirim erteleme / tarih kaydırma sayacını artırır. */
class IncrementRescheduleCountUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(taskId: Long): Task? {
        val task = taskRepository.getTaskById(taskId) ?: return null
        val updated = task.copy(rescheduleCount = task.rescheduleCount + 1)
        taskRepository.updateTask(updated)
        return updated
    }
}
