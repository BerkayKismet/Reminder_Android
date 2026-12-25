package com.example.lifeos.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.PersonalRoutineStep
import com.example.lifeos.domain.model.RoutineStepOutcome
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Bellek içi gerçek Room ile SQL, yabancı anahtar ve transaction davranışı. */
@RunWith(RobolectricTestRunner::class)
class RoomRepositoryTest {
    private val date = LocalDate.of(2026, 5, 4)
    private lateinit var database: TaskDatabase
    private lateinit var tasks: DefaultTaskRepository
    private var categoryId = 0L

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TaskDatabase::class.java,
        ).allowMainThreadQueries().build()
        tasks = DefaultTaskRepository(database)
        categoryId = runBlocking {
            DefaultCategoryRepository(database.categoryDao()).insertCategory(Category(name = "Ev", color = 1))
        }
    }

    @After
    fun tearDown() = database.close()

    private fun task(title: String = "İş") =
        Task(title = title, categoryId = categoryId, date = date, createdAt = 1)

    @Test
    fun deletedTaskMovesToTrashAndCanBeRestoredOrPurged() = runBlocking {
        val saved = tasks.insertTask(task())

        tasks.deleteTask(saved)
        assertEquals(emptyList<Task>(), tasks.getTasksByDateSync(date))
        assertEquals(listOf(saved.id), tasks.getTrashedTasks().map { it.id })

        assertNotNull(tasks.restoreFromTrash(saved.id))
        assertEquals(listOf(saved.id), tasks.getTasksByDateSync(date).map { it.id })

        assertEquals(listOf(saved.id), tasks.purgeTask(saved))
        assertNull(tasks.getTaskById(saved.id))
    }

    @Test
    fun insertingSameSeriesDateReturnsExistingOccurrence() = runBlocking {
        val anchor = tasks.insertTask(task())
        tasks.assignSeriesId(anchor.id, anchor.id)

        val duplicate = tasks.insertTask(task("Kopya").copy(seriesId = anchor.id))

        assertEquals(anchor.id, duplicate.id)
        assertEquals(1, tasks.getAllTasks().size)
    }

    @Test
    fun reorderPersistsGivenOrder() = runBlocking {
        val first = tasks.insertTask(task("A"))
        val second = tasks.insertTask(task("B"))

        tasks.reorderTasks(listOf(second.id, first.id))

        assertEquals(0, tasks.getTaskById(second.id)?.manualOrder)
        assertEquals(1, tasks.getTaskById(first.id)?.manualOrder)
    }

    @Test
    fun editingANoteKeepsThePreviousText() = runBlocking {
        val note = tasks.insertTask(task("Not").copy(kind = LifeItemKind.NOTE, description = "eski"))

        tasks.updateTask(note.copy(description = "yeni"))

        assertEquals("eski", tasks.getTaskById(note.id)!!.textRevisions.single().text.body)
    }

    @Test
    fun journalUpsertKeepsOneEntryPerDayWithHistory() = runBlocking {
        val journal = DefaultJournalRepository(database)
        val id = journal.upsertEntry(JournalEntry(entryDate = date, body = "ilk", createdAt = 1))

        val secondId = journal.upsertEntry(JournalEntry(entryDate = date, body = "son", createdAt = 2))

        val stored = journal.getAllEntries().single()
        assertEquals(id, secondId)
        assertEquals("son", stored.body)
        assertEquals(1L, stored.createdAt)
        assertEquals("ilk", stored.textRevisions.single().text.body)
    }

    @Test
    fun removingNotebookMovesItsNotesToDestination() = runBlocking {
        val notebooks = DefaultNotebookRepository(database)
        notebooks.createNotebook("A")
        notebooks.createNotebook("B")
        val (a, b) = notebooks.getNotebooks().sortedBy { it.title }
        val note = tasks.insertTask(task("Not").copy(kind = LifeItemKind.NOTE, date = null))
        notebooks.moveNote(note.id, a.id)

        notebooks.removeNotebook(a.id, b.id)

        assertEquals(b.id, tasks.getTaskById(note.id)?.notebookId)
        assertEquals(listOf(b), notebooks.getNotebooks())
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { notebooks.moveNote(note.id, a.id) }
        }
        Unit
    }

    @Test
    fun routineAdvanceRejectsAStaleCopy() = runBlocking {
        val routines = DefaultPersonalRoutineRepository(database)
        val draft = PersonalRoutine("Sabah", listOf(PersonalRoutineStep("Su", 1), PersonalRoutineStep("Yürü", 5)))
        val saved = draft.copy(id = routines.create(draft))
        val outcome = RoutineStepOutcome.entries.first()

        assertTrue(routines.advance(saved, date, outcome))
        assertFalse(routines.advance(saved, date, outcome))

        assertEquals(1, routines.observeAll().first().single().outcomes.size)
    }

    @Test
    fun goalUpdateFailsWhenStoredGoalChangedMeanwhile() = runBlocking {
        val goals = DefaultGoalRepository(database.goalDao(), database)
        val id = goals.insertGoal(Goal(title = "Koşu", categoryId = categoryId, startDate = date, createdAt = 1))
        val original = goals.getGoalById(id)!!
        goals.updateGoal(original.copy(currentValue = 3), expected = original)

        assertThrows(IllegalStateException::class.java) {
            runBlocking { goals.updateGoal(original.copy(currentValue = 9), expected = original) }
        }
        assertEquals(3, goals.getGoalById(id)?.currentValue)
    }
}
