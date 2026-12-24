package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.SharedCompletion
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/** Tamamlanmış ortak işte yapanın adını ekler veya düzeltir; tamamlanma zamanı korunur. */
class SetSharedCompletionMemberUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(
        taskId: Long,
        member: String,
        now: Long = System.currentTimeMillis(),
    ): Boolean = taskRepository.withTaskTransaction {
        val task = taskRepository.getTaskById(taskId)
            ?.takeIf { it.isCompleted && it.sharedListId != null && !it.isInTrash }
            ?: return@withTaskTransaction false
        val completion = SharedCompletion.of(task.sharedCompletion?.at ?: now, member)
        if (completion.by == null) return@withTaskTransaction false
        taskRepository.updateTask(task.copy(sharedCompletion = completion))
        true
    }
}
