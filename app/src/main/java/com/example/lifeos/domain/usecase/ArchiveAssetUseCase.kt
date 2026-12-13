package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Varlığı soft arşivler ve bağlı görevlerde [assetId] bağını koparır (FK null).
 */
class ArchiveAssetUseCase @Inject constructor(
    private val assetRepository: AssetRepository,
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(assetId: Long): Boolean {
        val asset = assetRepository.getAssetById(assetId) ?: return false
        if (asset.isArchived) return true
        taskRepository.clearAssetLinks(assetId)
        assetRepository.archiveAsset(assetId, archived = true)
        return true
    }
}
