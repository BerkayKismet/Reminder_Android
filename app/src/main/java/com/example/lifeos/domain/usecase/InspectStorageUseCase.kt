package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.storage.StorageAttachmentRef
import com.example.lifeos.domain.storage.StorageCleanupPreview
import com.example.lifeos.domain.storage.StorageInventory
import com.example.lifeos.domain.storage.StorageLinkKind
import com.example.lifeos.domain.storage.StorageManagementRules
import javax.inject.Inject

/**
 * Depolama envanteri ve güvenli orphan temizliği (S9).
 */
class InspectStorageUseCase @Inject constructor(
    private val attachmentRepository: AttachmentRepository,
    private val taskRepository: TaskRepository,
    private val personRepository: PersonRepository,
    private val assetRepository: AssetRepository,
    private val projectRepository: ProjectRepository,
) {
    suspend fun loadInventory(): StorageInventory {
        val diskFiles = attachmentRepository.listDiskFiles()
        val attachments = attachmentRepository.getAllAttachments()
        val taskTitles = taskRepository.getAllTasks().associate { it.id to it.title }
        val personTitles = personRepository.getAllPeople().associate { it.id to it.displayName }
        val assetTitles = assetRepository.getAllAssets().associate { it.id to it.displayName }
        val projectTitles = projectRepository.getAllProjects().associate { it.id to it.title }

        val refs = attachments.map { attachment ->
            val link = resolveLink(attachment, taskTitles, personTitles, assetTitles, projectTitles)
            StorageAttachmentRef(
                id = attachment.id,
                displayName = attachment.displayName,
                relativePath = attachment.relativePath,
                sizeBytes = attachment.sizeBytes,
                linkKind = link.first,
                linkTitle = link.second,
            )
        }
        return StorageManagementRules.buildInventory(diskFiles, refs)
    }

    fun previewCleanup(inventory: StorageInventory): StorageCleanupPreview =
        StorageManagementRules.cleanupPreview(inventory)

    /**
     * Önizlemedeki orphan dosyaları siler. Kullanımdaki dosyalar elenir.
     * @return silinen dosya sayısı
     */
    suspend fun deleteOrphans(preview: StorageCleanupPreview): Int {
        if (preview.isEmpty) return 0
        val inventory = loadInventory()
        val paths = StorageManagementRules.safeDeletePaths(preview, inventory)
        paths.forEach { attachmentRepository.deleteFile(it) }
        return paths.size
    }

    private fun resolveLink(
        attachment: Attachment,
        taskTitles: Map<Long, String>,
        personTitles: Map<Long, String>,
        assetTitles: Map<Long, String>,
        projectTitles: Map<Long, String>,
    ): Pair<StorageLinkKind, String?> = when {
        attachment.taskId != null ->
            StorageLinkKind.TASK to taskTitles[attachment.taskId]
        attachment.personId != null ->
            StorageLinkKind.PERSON to personTitles[attachment.personId]
        attachment.assetId != null ->
            StorageLinkKind.ASSET to assetTitles[attachment.assetId]
        attachment.projectId != null ->
            StorageLinkKind.PROJECT to projectTitles[attachment.projectId]
        else ->
            StorageLinkKind.TASK to null
    }
}
