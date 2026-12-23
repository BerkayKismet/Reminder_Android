package com.example.lifeos

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupRecordJson
import com.example.lifeos.data.backup.restoreAttachmentFiles
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.data.repository.AttachmentFileStore
import com.example.lifeos.data.repository.DefaultAttachmentRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.AddAttachmentParams
import com.example.lifeos.domain.usecase.AddAttachmentUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VoiceNotePersistenceTest {
    @Test
    fun savedAudioSurvivesJsonRoundTripAndCanBeDeletedWithoutDeletingTheNote() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        val repository = DefaultAttachmentRepository(database.attachmentDao(), AttachmentFileStore(context))
        val bytes = byteArrayOf(0, 0, 0, 24, 102, 116, 121, 112)
        try {
            database.categoryDao().insertCategory(CategoryEntity(id = 1, name = "Genel", color = 0L))
            val noteId = database.taskDao().insertTask(Task(title = "Not", kind = LifeItemKind.NOTE, categoryId = 1).toEntity())
            val saved = requireNotNull(
                AddAttachmentUseCase(repository)(AddAttachmentParams("Ses.m4a", "audio/mp4", bytes, taskId = noteId)),
            )
            val json = BackupRecordJson.attachmentsToJson(repository.getAllAttachments(), repository::readBytes)
            val payloads = BackupRecordJson.attachmentsFrom(JSONArray(json.toString()))
            assertTrue(BackupRecordJson.attachmentsFrom(null).isEmpty())
            restoreAttachmentFiles(payloads, repository::writeBytesAtRelativePath, repository::deleteFile) { attachments ->
                repository.replaceAllAttachments(attachments)
                listOf(saved.relativePath)
            }

            val restored = repository.observeForTask(noteId).first().single()
            assertEquals("audio/mp4", restored.mimeType)
            assertArrayEquals(bytes, repository.readBytes(restored.relativePath))
            assertNull(repository.readBytes(saved.relativePath))

            repository.deleteAttachment(restored)
            assertTrue(repository.observeForTask(noteId).first().isEmpty())
            assertNull(repository.readBytes(restored.relativePath))
            assertNotNull(database.taskDao().getTaskById(noteId))
        } finally {
            repository.getAllAttachments().forEach { repository.deleteAttachment(it) }
            database.close()
        }
    }
}
