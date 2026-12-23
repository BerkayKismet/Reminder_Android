package com.example.lifeos

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupNoteLinkJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.data.repository.DefaultNoteLinkRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteLinkPersistenceTest {
    @Test
    fun roomAndSnapshotRoundTripThenUnlinkPreservingBothRecords() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TaskDatabase::class.java,
        ).build()
        try {
            database.categoryDao().insertCategory(CategoryEntity(id = 1, name = "Genel", color = 0L))
            val tasks = database.taskDao()
            val noteId = tasks.insertTask(Task(title = "Not", kind = LifeItemKind.NOTE, categoryId = 1).toEntity())
            val targetId = tasks.insertTask(Task(title = "Görev", categoryId = 1).toEntity())
            val repository = DefaultNoteLinkRepository(database)
            val link = NoteLink(noteId, NoteLinkKind.TASK, targetId, "checklist-id")
            repository.add(link)
            repository.add(link)
            assertEquals(listOf(link), repository.observeLinks().first())

            val dao = database.noteLinkDao()
            val stored = dao.getAll()
            val snapshot = BackupNoteLinkJson.encode(stored).toString()
            assertEquals(stored, BackupNoteLinkJson.decode(JSONArray(snapshot)))
            assertTrue(BackupNoteLinkJson.decode(null).isEmpty())

            repository.remove(link)
            assertTrue(dao.getAll().isEmpty())
            assertNotNull(tasks.getTaskById(noteId))
            assertNotNull(tasks.getTaskById(targetId))
        } finally {
            database.close()
        }
    }
}
