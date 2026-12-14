package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

data class MergeTaskTagsResult(
    val affectedCount: Int,
    val from: String,
    val into: String,
)

/** T6: etiket birleştirme — kayıt çoğalmaz, etkilenen görevler güncellenir. */
class MergeTaskTagsUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(from: String, into: String): MergeTaskTagsResult? {
        val tasks = taskRepository.getAllTasks()
        val merge = TaskTagRules.mergeAcrossTasks(tasks, from = from, into = into) ?: return null
        for (task in merge.updatedTasks) {
            taskRepository.updateTask(task)
        }
        return MergeTaskTagsResult(
            affectedCount = merge.affectedCount,
            from = merge.from,
            into = merge.into,
        )
    }
}
