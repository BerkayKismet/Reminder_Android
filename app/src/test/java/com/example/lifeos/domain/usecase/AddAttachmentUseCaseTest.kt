package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.repository.AttachmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AddAttachmentUseCaseTest {

    @Test
    fun store_requiresParentAndBytes() = runBlocking {
        val repo = FakeAttachmentRepository()
        val useCase = AddAttachmentUseCase(repo)
        assertNull(
            useCase(
                AddAttachmentParams(
                    displayName = "foto.jpg",
                    mimeType = "image/jpeg",
                    bytes = byteArrayOf(1, 2, 3),
                ),
            ),
        )
        assertNull(
            useCase(
                AddAttachmentParams(
                    displayName = "foto.jpg",
                    mimeType = "image/jpeg",
                    bytes = byteArrayOf(),
                    taskId = 1L,
                ),
            ),
        )
        val saved = useCase(
            AddAttachmentParams(
                displayName = "foto.jpg",
                mimeType = "image/jpeg",
                bytes = byteArrayOf(1, 2, 3),
                taskId = 9L,
            ),
        )
        assertNotNull(saved)
        assertEquals(9L, saved!!.taskId)
        assertEquals(1, repo.attachments.size)
        assertEquals("attachments/stored.bin", saved.relativePath)
    }

    @Test
    fun voiceRecordingIsStoredAndDeletedAsAnAttachmentOfItsNote() = runBlocking {
        val repository = FakeAttachmentRepository()
        val recording = requireNotNull(
            AddAttachmentUseCase(repository)(
                AddAttachmentParams("Ses.m4a", "audio/mp4", byteArrayOf(1, 2, 3), taskId = 42L),
            ),
        )

        assertEquals("audio/mp4", recording.mimeType)
        assertEquals("Ses.m4a", recording.displayName)
        assertEquals(3L, recording.sizeBytes)
        assertEquals(42L, recording.taskId)
        assertEquals(listOf(recording), repository.getAllAttachments())

        repository.deleteAttachment(recording)
        assertEquals(emptyList<Attachment>(), repository.getAllAttachments())
    }

    private class FakeAttachmentRepository : AttachmentRepository {
        val attachments = mutableListOf<Attachment>()
        private var nextId = 1L

        override fun observeForTask(taskId: Long): Flow<List<Attachment>> =
            flowOf(attachments.filter { it.taskId == taskId })

        override fun observeForPerson(personId: Long): Flow<List<Attachment>> =
            flowOf(attachments.filter { it.personId == personId })

        override fun observeForAsset(assetId: Long): Flow<List<Attachment>> =
            flowOf(attachments.filter { it.assetId == assetId })

        override fun observeForProject(projectId: Long): Flow<List<Attachment>> =
            flowOf(attachments.filter { it.projectId == projectId })

        override fun observeAllAttachments(): Flow<List<Attachment>> = flowOf(attachments.toList())

        override suspend fun getAllAttachments(): List<Attachment> = attachments.toList()

        override suspend fun getAttachmentById(id: Long): Attachment? =
            attachments.find { it.id == id }

        override suspend fun insertAttachment(attachment: Attachment): Long {
            val id = nextId++
            attachments += attachment.copy(id = id)
            return id
        }

        override suspend fun deleteAttachment(attachment: Attachment) {
            attachments.removeAll { it.id == attachment.id }
        }

        override suspend fun replaceAllAttachments(attachments: List<Attachment>) {
            this.attachments.clear()
            this.attachments.addAll(attachments)
        }

        override suspend fun clearTaskLinks(taskId: Long) {
            attachments.removeAll { it.taskId == taskId }
        }

        override suspend fun clearPersonLinks(personId: Long) {
            attachments.removeAll { it.personId == personId }
        }

        override suspend fun clearAssetLinks(assetId: Long) {
            attachments.removeAll { it.assetId == assetId }
        }

        override suspend fun clearProjectLinks(projectId: Long) {
            attachments.removeAll { it.projectId == projectId }
        }

        override suspend fun storeBytes(
            displayName: String,
            mimeType: String,
            bytes: ByteArray,
            taskId: Long?,
            personId: Long?,
            assetId: Long?,
            projectId: Long?,
        ): Attachment {
            val draft = Attachment(
                displayName = displayName,
                relativePath = "attachments/stored.bin",
                mimeType = mimeType,
                sizeBytes = bytes.size.toLong(),
                taskId = taskId,
                personId = personId,
                assetId = assetId,
                projectId = projectId,
            )
            val id = insertAttachment(draft)
            return draft.copy(id = id)
        }

        override suspend fun readBytes(relativePath: String): ByteArray? = byteArrayOf(1, 2, 3)

        override suspend fun writeBytesAtRelativePath(relativePath: String, bytes: ByteArray) = Unit

        override suspend fun deleteFile(relativePath: String) = Unit

        override suspend fun listDiskFiles() = emptyList<com.example.lifeos.domain.storage.DiskFileRef>()
    }
}
