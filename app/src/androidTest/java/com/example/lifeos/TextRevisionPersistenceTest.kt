package com.example.lifeos

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupRecordJson
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.repository.DefaultJournalRepository
import com.example.lifeos.data.repository.DefaultTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RecordText
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.UpsertJournalEntryParams
import com.example.lifeos.domain.usecase.UpsertJournalEntryUseCase
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TextRevisionPersistenceTest {
    @Test
    fun noteRestorePreservesDisplacedTextAndSurvivesBackup() = runBlocking {
        val db = database()
        try {
            db.categoryDao().insertCategory(CategoryEntity(id = 1, name = "General", color = 0L))
            val repository = DefaultTaskRepository(db)
            val original = Task(title = "First", description = "Line one\nLine two", categoryId = 1, kind = LifeItemKind.NOTE)
            val id = repository.insertTask(original).id
            val edited = original.copy(id = id, title = "Second", description = "", isStarred = true)
            repository.updateTask(edited)
            repository.updateTask(edited.copy(isArchived = true))
            val current = requireNotNull(repository.getTaskById(id))
            val previous = current.textRevisions.single().text
            assertEquals(RecordText(original.description, original.title), previous)

            repository.updateTask(current.copy(title = requireNotNull(previous.title), description = previous.body))
            val restored = requireNotNull(repository.getTaskById(id))
            assertEquals(original.description, restored.description)
            assertEquals(RecordText(edited.description, edited.title), restored.textRevisions.first().text)
            assertTrue(restored.isArchived && restored.isStarred)

            val json = BackupTaskJson.tasksToJson(listOf(restored)).toString()
            assertEquals(restored, BackupTaskJson.tasksFrom(JSONArray(json)).single())
            val old = JSONArray("""[{"id":1,"title":"Legacy","categoryId":1,"kind":"NOTE"}]""")
            assertTrue(BackupTaskJson.tasksFrom(old).single().textRevisions.isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun journalRestorePreservesDisplacedTextAndSurvivesBackup() = runBlocking {
        val db = database()
        try {
            val repository = DefaultJournalRepository(db)
            val save = UpsertJournalEntryUseCase(repository)
            val date = LocalDate.of(2025, 6, 14)
            val original = requireNotNull(save(UpsertJournalEntryParams(entryDate = date, body = "First")))
            requireNotNull(save(UpsertJournalEntryParams(entryDate = date, body = "Second")))
            val current = requireNotNull(repository.getEntryForDate(date))
            val previous = current.textRevisions.single().text
            assertEquals(RecordText("First"), previous)

            val restored = requireNotNull(save(UpsertJournalEntryParams(entryDate = date, body = previous.body)))
            assertEquals(original.id, restored.id)
            assertEquals(original.body, restored.body)
            assertEquals(RecordText("Second"), restored.textRevisions.first().text)

            val json = BackupRecordJson.journalEntriesToJson(listOf(restored)).toString()
            val decoded = BackupRecordJson.journalEntriesFrom(JSONArray(json))
            repository.replaceAllEntries(decoded)
            assertEquals(restored, repository.getEntryForDate(date))
            val old = JSONArray("""[{"id":1,"entryDate":"2025-06-14","body":"Legacy"}]""")
            val legacy = BackupRecordJson.journalEntriesFrom(old).single()
            assertEquals("Legacy", legacy.body)
            assertTrue(legacy.textRevisions.isEmpty())
        } finally {
            db.close()
        }
    }

    private fun database(): TaskDatabase = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        TaskDatabase::class.java,
    ).build()
}
