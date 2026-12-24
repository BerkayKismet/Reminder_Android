package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Varlığı soft arşivler ve bağlı görevlerde [assetId] bağını koparır (FK null).
 * İade / garanti / yenileme hatırlatmaları varlıkla birlikte çöpe taşınır.
 */
class ArchiveAssetUseCase @Inject constructor(
    private val assetRepository: AssetRepository,
    private val taskRepository: TaskRepository,
) {
    /** Alarmı kapatılacak görev kimlikleri; varlık bulunamazsa null. */
    suspend operator fun invoke(assetId: Long): List<Long>? = taskRepository.withTaskTransaction {
        val asset = assetRepository.getAssetById(assetId) ?: return@withTaskTransaction null
        if (asset.isArchived) return@withTaskTransaction emptyList()
        val dates = taskRepository.getTasksByAssetId(assetId)
            .filter { it.assetDateKind != null && !it.isInTrash }
            // Tamamlanmış bakım işleri geçmişte kalır.
            .filterNot { it.assetDateKind == AssetDateKind.MAINTENANCE && it.isCompleted }
        dates.forEach { taskRepository.deleteTask(it) }
        taskRepository.clearAssetLinks(assetId)
        assetRepository.archiveAsset(assetId, archived = true)
        dates.map { it.id }
    }
}
