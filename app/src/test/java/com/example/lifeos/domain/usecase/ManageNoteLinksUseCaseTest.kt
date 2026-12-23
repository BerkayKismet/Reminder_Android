package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.NoteLinkRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManageNoteLinksUseCaseTest {
    private val tasks = FakeTaskRepository()
    private val links = FakeLinks()
    private val people = FakePersonRepository()
    private val assets = FakeAssetRepository()
    private val projects = UpsertProjectUseCaseTest.FakeProjectRepository()
    private val manage = ManageNoteLinksUseCase(
        tasks, links, people, assets, projects, AddTaskUseCase(tasks, EnsureRepeatingTasksUseCase(tasks)),
    )

    @Test
    fun linksAllRecordTypesAndRemovesOnlyTheRelationship() = runBlocking {
        val note = insertNote()
        val otherNote = insertNote()
        val task = tasks.insertTask(Task(title = "Existing task", categoryId = 1))
        val person = people.insertPerson(Person(displayName = "Person"))
        val asset = assets.insertAsset(Asset(displayName = "Asset"))
        val project = projects.insertProject(Project(title = "Project", categoryId = 1))

        val targets = mapOf(
            NoteLinkKind.NOTE to otherNote.id,
            NoteLinkKind.TASK to task.id,
            NoteLinkKind.PERSON to person,
            NoteLinkKind.ASSET to asset,
            NoteLinkKind.PROJECT to project,
        )
        targets.forEach { (kind, id) -> manage.link(note.id, kind, id) }
        manage.link(otherNote.id, NoteLinkKind.NOTE, note.id)
        assertEquals(targets.map { (kind, id) -> NoteLink(note.id, kind, id) }.toSet(), links.rows)

        manage.unlink(NoteLink(note.id, NoteLinkKind.NOTE, otherNote.id))
        assertEquals(4, links.rows.size)
        assertEquals(note, tasks.getTaskById(note.id))
        assertEquals(otherNote, tasks.getTaskById(otherNote.id))
    }

    @Test
    fun convertsSelectedLinesIntoPrivateUndatedTasksAndKeepsSource() = runBlocking {
        val note = insertNote(isPrivate = true)
        manage.convert(note, setOf(3, 0), parentId = null)

        val created = tasks.getAllTasks().filter { it.kind == LifeItemKind.TASK }
        assertEquals(listOf("First", "Last"), created.map(Task::title))
        created.forEach {
            assertNull(it.date)
            assertTrue(it.isPrivate)
            assertFalse(it.hasNotification)
            assertTrue(NoteLink(note.id, NoteLinkKind.TASK, it.id) in links.rows)
        }
        assertEquals(note, tasks.getTaskById(note.id))
    }

    @Test
    fun appendsChecklistRowsWithIndependentLinksAndPreservesExistingRows() = runBlocking {
        val note = insertNote()
        val previous = SubTask(title = "Previous", isCompleted = true)
        val parent = tasks.insertTask(Task(title = "Parent", categoryId = 1, subtasks = listOf(previous)))

        manage.convert(note, setOf(1, 3), parent.id)
        val checklist = requireNotNull(tasks.getTaskById(parent.id)).subtasks
        assertEquals(previous, checklist.first())
        assertEquals(listOf("Middle", "Last"), checklist.drop(1).map(SubTask::title))
        assertEquals(checklist.drop(1).map { NoteLink(note.id, NoteLinkKind.TASK, parent.id, it.id) }.toSet(), links.rows)
        assertEquals(note, tasks.getTaskById(note.id))
    }

    @Test
    fun rejectsStaleSelectionAndPrivateSubtaskInPublicParentThenAllowsRetry() = runBlocking {
        val note = insertNote(isPrivate = true)
        val parent = tasks.insertTask(Task(title = "Parent", categoryId = 1))
        val updated = note.copy(description = "Replacement")
        tasks.updateTask(updated)

        assertTrue(runCatching { manage.convert(note, setOf(0), null) }.isFailure)
        assertTrue(runCatching { manage.convert(updated, setOf(0), parent.id) }.isFailure)
        assertTrue(links.rows.isEmpty())
        assertEquals(2, tasks.getAllTasks().size)

        tasks.updateTask(parent.copy(isPrivate = true))
        manage.convert(updated, setOf(0), parent.id)
        assertEquals("Replacement", tasks.getTaskById(parent.id)?.subtasks?.single()?.title)
    }

    @Test
    fun topicUnlinkClearsBothProjectRelationshipsAndPreservesTheDecisionNote() = runBlocking {
        val projectId = projects.insertProject(Project(title = "Service", categoryId = 1))
        val note = insertNote().copy(projectId = projectId, personId = 9)
        tasks.updateTask(note)
        manage.link(note.id, NoteLinkKind.PROJECT, projectId)
        val otherLink = NoteLink(note.id, NoteLinkKind.PERSON, 9)
        links.add(otherLink)

        manage.unlinkTopicRecord(NoteLinkKind.PROJECT, projectId, note.id)

        assertEquals(note.copy(projectId = null), tasks.getTaskById(note.id))
        assertEquals(setOf(otherLink), links.rows)
    }

    @Test
    fun topicUnlinkPreservesACompletedTaskAndIgnoresARelationshipThatHasMoved() = runBlocking {
        val task = tasks.insertTask(Task(title = "Service", categoryId = 1, assetId = 8, isCompleted = true))

        manage.unlinkTopicRecord(NoteLinkKind.ASSET, 7, task.id)
        assertEquals(task, tasks.getTaskById(task.id))

        manage.unlinkTopicRecord(NoteLinkKind.ASSET, 8, task.id)
        assertEquals(task.copy(assetId = null), tasks.getTaskById(task.id))
    }

    private suspend fun insertNote(isPrivate: Boolean = false): Task = tasks.insertTask(
        Task(
            title = "Source",
            description = " First \r\nMiddle\r\n\r\nLast",
            categoryId = 1,
            kind = LifeItemKind.NOTE,
            isPrivate = isPrivate,
        ),
    )

    private class FakeLinks : NoteLinkRepository {
        val rows = mutableSetOf<NoteLink>()

        override fun observeLinks() = flowOf(rows.toList())
        override suspend fun add(link: NoteLink) { rows.add(link) }
        override suspend fun remove(link: NoteLink) { rows.remove(link) }
    }
}
