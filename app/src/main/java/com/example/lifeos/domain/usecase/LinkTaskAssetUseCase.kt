package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.LifeLinkRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Göreve varlık bağlar veya bağı kaldırır. Kind / arşiv kurallarına uyar.
 */
class LinkTaskAssetUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val assetRepository: AssetRepository,
) {
    suspend operator fun invoke(taskId: Long, assetId: Long?): Task? {
        val task = taskRepository.getTaskById(taskId) ?: return null
        val assetArchived = assetId?.let { id ->
            assetRepository.getAssetById(id)?.isArchived == true
        } ?: false
        val resolved = LifeLinkRules.resolveAssetId(
            kind = task.kind,
            assetId = assetId,
            assetArchived = assetArchived,
        )
        if (task.assetId == resolved) return task
        val updated = task.copy(assetId = resolved)
        taskRepository.updateTask(updated)
        return updated
    }
}
