package com.example.lifeos

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupNotebookJson
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.data.repository.DefaultNotebookRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Notebook
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotebookPersistenceTest {
    @Test
    fun pinAndMovePreserveNotesAcrossArchiveAndNotebookRemoval() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TaskDatabase::class.java,
        ).build()
        try {
            val repository = DefaultNotebookRepository(database)
            repository.createNotebook(" Kaynak ")
            repository.createNotebook("Hedef")
            val (source, destination) = repository.getNotebooks()
            assertEquals("Kaynak", source.title)
            database.categoryDao().insertCategory(CategoryEntity(id = 1, name = "Genel", color = 0L))
            val taskDao = database.taskDao()
            val older = taskDao.insertTask(note("Eski", 1L).toEntity())
            val newer = taskDao.insertTask(note("Yeni", 2L).toEntity())

            repository.moveNote(older, source.id)
            repository.moveNote(newer, source.id)
            repository.setPinned(older, true)
            assertEquals(listOf(older, newer), repository.observeNotes().first().map { it.id })
            taskDao.updateTaskArchived(older, true)
            taskDao.updateDeletedAt(newer, 123L)

            assertTrue(runCatching { repository.removeNotebook(source.id, -1) }.isFailure)
            assertEquals(source.id, taskDao.getTaskById(older)?.notebookId)
            repository.removeNotebook(source.id, destination.id)

            assertEquals(listOf(destination), repository.getNotebooks())
            val archived = taskDao.getTaskById(older)!!.toDomain()
            assertTrue(archived.isArchived && archived.isNotePinned)
            assertEquals(destination.id, archived.notebookId)
            assertEquals(destination.id, taskDao.getTaskById(newer)?.notebookId)
            repository.removeNotebook(destination.id, null)
            assertNull(taskDao.getTaskById(older)?.notebookId)
        } finally {
            database.close()
        }
    }

    @Test
    fun jsonAndRoomMappingPreserveNotebookAndPinWithLegacyDefaults() {
        val notebooks = listOf(Notebook(10, "Defter"))
        val notes = listOf(note("Not", 1L).copy(notebookId = 10, isNotePinned = true, isArchived = true))
        assertEquals(notebooks, BackupNotebookJson.decode(JSONArray(BackupNotebookJson.encode(notebooks).toString())))
        val restored = BackupTaskJson.tasksFrom(JSONArray(BackupTaskJson.tasksToJson(notes).toString())).single()
        assertEquals(10L, restored.notebookId)
        assertTrue(restored.isNotePinned && restored.isArchived)
        assertEquals(restored, restored.toEntity().toDomain())

        val legacy = BackupTaskJson.tasksFrom(JSONArray("""[{"id":1,"title":"Eski","categoryId":1,"kind":"NOTE"}]""")).single()
        assertTrue(BackupNotebookJson.decode(null).isEmpty())
        assertNull(legacy.notebookId)
        assertFalse(legacy.isNotePinned)
    }

    private fun note(title: String, createdAt: Long) = Task(
        title = title, createdAt = createdAt, categoryId = 1, kind = LifeItemKind.NOTE, hasNotification = false,
    )
}
