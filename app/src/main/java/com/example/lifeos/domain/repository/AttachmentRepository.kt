package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.storage.DiskFileRef
import kotlinx.coroutines.flow.Flow

/**
 * Ek meta + app-files kopyası. [storeBytes] / [readBytes] yedek ve picker için.
 */
interface AttachmentRepository {
    fun observeForTask(taskId: Long): Flow<List<Attachment>>
    fun observeForPerson(personId: Long): Flow<List<Attachment>>
    fun observeForAsset(assetId: Long): Flow<List<Attachment>>
    fun observeForProject(projectId: Long): Flow<List<Attachment>>
    fun observeAllAttachments(): Flow<List<Attachment>>
    suspend fun getAllAttachments(): List<Attachment>
    suspend fun getAttachmentById(id: Long): Attachment?
    suspend fun insertAttachment(attachment: Attachment): Long
    suspend fun deleteAttachment(attachment: Attachment)
    suspend fun replaceAllAttachments(attachments: List<Attachment>)
    suspend fun clearTaskLinks(taskId: Long)
    suspend fun clearPersonLinks(personId: Long)
    suspend fun clearAssetLinks(assetId: Long)
    suspend fun clearProjectLinks(projectId: Long)

    /**
     * Kaynak baytları app files altına kopyalar; dönen modelde [Attachment.relativePath] dolu.
     */
    suspend fun storeBytes(
        displayName: String,
        mimeType: String,
        bytes: ByteArray,
        taskId: Long? = null,
        personId: Long? = null,
        assetId: Long? = null,
        projectId: Long? = null,
    ): Attachment

    suspend fun readBytes(relativePath: String): ByteArray?

    /** Yedekten geri yüklerken path + içerik yazar (DB satırı ayrı). */
    suspend fun writeBytesAtRelativePath(relativePath: String, bytes: ByteArray)

    suspend fun deleteFile(relativePath: String)

    /** `attachments/` altındaki dosyalar (DB satırı olsun olmasın). */
    suspend fun listDiskFiles(): List<DiskFileRef>
}
