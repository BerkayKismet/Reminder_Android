package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.storage.DiskFileRef
import com.example.lifeos.domain.storage.StorageLinkKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class InspectStorageUseCaseTest {
    private val attachments = StorageAttachments()
    private val tasks = FakeTaskRepository().apply {
        tasks += Task(id = 1, title = "Fatura", categoryId = 1)
    }
    private val useCase = InspectStorageUseCase(
        attachments,
        tasks,
        FakePersonRepository(),
        FakeAssetRepository(),
        UpsertProjectUseCaseTest.FakeProjectRepository(),
    )

    @Test
    fun inventoryResolvesLinkTitleAndMarksOrphans() = runBlocking {
        attachments.rows += attachment("attachments/a.pdf", taskId = 1)
        attachments.disk += DiskFileRef("attachments/a.pdf", 10)
        attachments.disk += DiskFileRef("attachments/orphan.pdf", 20)

        val inventory = useCase.loadInventory()

        val linked = inventory.inUseEntries.single()
        assertEquals(StorageLinkKind.TASK, linked.linkKind)
        assertEquals("Fatura", linked.linkTitle)
        assertEquals("attachments/orphan.pdf", inventory.orphanEntries.single().relativePath)
    }

    @Test
    fun deleteOrphansRechecksLinksBeforeDeleting() = runBlocking {
        attachments.disk += DiskFileRef("attachments/a.pdf", 10)
        attachments.disk += DiskFileRef("attachments/b.pdf", 20)
        val preview = useCase.previewCleanup(useCase.loadInventory())
        // Önizlemeden sonra a.pdf bir göreve bağlanıyor; silinmemeli.
        attachments.rows += attachment("attachments/a.pdf", taskId = 1)

        val deleted = useCase.deleteOrphans(preview)

        assertEquals(1, deleted)
        assertEquals(listOf("attachments/b.pdf"), attachments.deleted)
    }

    private fun attachment(path: String, taskId: Long) = Attachment(
        id = 1,
        displayName = "ek",
        relativePath = path,
        mimeType = "application/pdf",
        taskId = taskId,
        createdAt = 0,
    )
}

internal class StorageAttachments : AttachmentRepository {
    val rows = mutableListOf<Attachment>()
    val disk = mutableListOf<DiskFileRef>()
    val deleted = mutableListOf<String>()

    override suspend fun getAllAttachments(): List<Attachment> = rows.toList()
    override suspend fun listDiskFiles(): List<DiskFileRef> = disk.toList()
    override suspend fun deleteFile(relativePath: String) {
        deleted += relativePath
    }

    override fun observeForTask(taskId: Long): Flow<List<Attachment>> = emptyFlow()
    override fun observeForPerson(personId: Long): Flow<List<Attachment>> = emptyFlow()
    override fun observeForAsset(assetId: Long): Flow<List<Attachment>> = emptyFlow()
    override fun observeForProject(projectId: Long): Flow<List<Attachment>> = emptyFlow()
    override fun observeAllAttachments(): Flow<List<Attachment>> = emptyFlow()
    override suspend fun getAttachmentById(id: Long): Attachment? = null
    override suspend fun insertAttachment(attachment: Attachment): Long = error("unused")
    override suspend fun deleteAttachment(attachment: Attachment) = error("unused")
    override suspend fun replaceAllAttachments(attachments: List<Attachment>) = error("unused")
    override suspend fun clearTaskLinks(taskId: Long) = error("unused")
    override suspend fun clearPersonLinks(personId: Long) = error("unused")
    override suspend fun clearAssetLinks(assetId: Long) = error("unused")
    override suspend fun clearProjectLinks(projectId: Long) = error("unused")
    override suspend fun storeBytes(
        displayName: String,
        mimeType: String,
        bytes: ByteArray,
        taskId: Long?,
        personId: Long?,
        assetId: Long?,
        projectId: Long?,
    ): Attachment = error("unused")

    override suspend fun readBytes(relativePath: String): ByteArray? = null
    override suspend fun writeBytesAtRelativePath(relativePath: String, bytes: ByteArray) = error("unused")
}
