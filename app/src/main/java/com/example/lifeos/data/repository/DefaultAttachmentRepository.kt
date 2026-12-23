package com.example.lifeos.data.repository

import com.example.lifeos.data.local.dao.AttachmentDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.storage.DiskFileRef
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class DefaultAttachmentRepository @Inject constructor(
    private val attachmentDao: AttachmentDao,
    private val fileStore: AttachmentFileStore,
) : AttachmentRepository {

    override fun observeForTask(taskId: Long): Flow<List<Attachment>> =
        attachmentDao.observeForTask(taskId).map { list -> list.map { it.toDomain() } }

    override fun observeForPerson(personId: Long): Flow<List<Attachment>> =
        attachmentDao.observeForPerson(personId).map { list -> list.map { it.toDomain() } }

    override fun observeForAsset(assetId: Long): Flow<List<Attachment>> =
        attachmentDao.observeForAsset(assetId).map { list -> list.map { it.toDomain() } }

    override fun observeForProject(projectId: Long): Flow<List<Attachment>> =
        attachmentDao.observeForProject(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeAllAttachments(): Flow<List<Attachment>> =
        attachmentDao.observeAllAttachments().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllAttachments(): List<Attachment> =
        attachmentDao.getAllAttachments().map { it.toDomain() }

    override suspend fun getAttachmentById(id: Long): Attachment? =
        attachmentDao.getAttachmentById(id)?.toDomain()

    override suspend fun insertAttachment(attachment: Attachment): Long =
        attachmentDao.insertAttachment(attachment.toEntity())

    override suspend fun deleteAttachment(attachment: Attachment) {
        attachmentDao.deleteAttachment(attachment.toEntity())
        fileStore.delete(attachment.relativePath)
    }

    override suspend fun replaceAllAttachments(attachments: List<Attachment>) {
        attachmentDao.deleteAllAttachments()
        if (attachments.isNotEmpty()) {
            attachmentDao.insertAttachments(attachments.map { it.toEntity() })
        }
    }

    override suspend fun clearTaskLinks(taskId: Long) {
        val snapshot = getAllAttachments().filter { it.taskId == taskId }
        attachmentDao.deleteForTask(taskId)
        snapshot.forEach { fileStore.delete(it.relativePath) }
    }

    override suspend fun clearPersonLinks(personId: Long) {
        val snapshot = getAllAttachments().filter { it.personId == personId }
        attachmentDao.deleteForPerson(personId)
        snapshot.forEach { fileStore.delete(it.relativePath) }
    }

    override suspend fun clearAssetLinks(assetId: Long) {
        val snapshot = getAllAttachments().filter { it.assetId == assetId }
        attachmentDao.deleteForAsset(assetId)
        snapshot.forEach { fileStore.delete(it.relativePath) }
    }

    override suspend fun clearProjectLinks(projectId: Long) {
        val snapshot = getAllAttachments().filter { it.projectId == projectId }
        attachmentDao.deleteForProject(projectId)
        snapshot.forEach { fileStore.delete(it.relativePath) }
    }

    override suspend fun storeBytes(
        displayName: String,
        mimeType: String,
        bytes: ByteArray,
        taskId: Long?,
        personId: Long?,
        assetId: Long?,
        projectId: Long?,
    ): Attachment = withContext(NonCancellable) {
        val stored = fileStore.writeNewFile(displayName, bytes)
        val draft = Attachment(
            displayName = displayName.trim(),
            relativePath = stored.relativePath,
            mimeType = mimeType.trim().ifEmpty { "application/octet-stream" },
            sizeBytes = stored.sizeBytes,
            taskId = taskId,
            personId = personId,
            assetId = assetId,
            projectId = projectId,
        )
        try {
            val id = attachmentDao.insertAttachment(draft.toEntity())
            draft.copy(id = id)
        } catch (failure: Exception) {
            fileStore.delete(stored.relativePath)
            throw failure
        }
    }

    override suspend fun readBytes(relativePath: String): ByteArray? =
        fileStore.readBytes(relativePath)

    override suspend fun writeBytesAtRelativePath(relativePath: String, bytes: ByteArray) {
        fileStore.writeAtRelativePath(relativePath, bytes)
    }

    override suspend fun deleteFile(relativePath: String) {
        fileStore.delete(relativePath)
    }

    override suspend fun listDiskFiles(): List<DiskFileRef> =
        fileStore.listFiles().map { DiskFileRef(it.relativePath, it.sizeBytes) }
}
