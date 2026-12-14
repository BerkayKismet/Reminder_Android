package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.TaskCopyRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

/**
 * T5: kaydı yeni tarihe alt görevleriyle kopyalar.
 * Kaynak değişmez; tamamlanma / seri / erteleme geçmişi kopyaya girmez.
 */
class CopyTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(
        taskId: Long,
        targetDate: LocalDate,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): Task? {
        val source = taskRepository.getTaskById(taskId) ?: return null
        if (!TaskCopyRules.canCopy(source)) return null
        val draft = TaskCopyRules.draftForNewDate(
            source = source,
            targetDate = targetDate,
            manualOrder = taskRepository.nextManualOrder(targetDate),
            nowEpochMillis = nowEpochMillis,
        )
        return taskRepository.insertTask(draft)
    }
}
