package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.DecisionEntry
import com.example.lifeos.domain.model.DecisionNote
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveDecisionNoteUseCaseTest {
    private val today = LocalDate.of(2026, 3, 10)
    private val reviewTime = LocalTime.of(8, 30)
    private val projects = UpsertProjectUseCaseTest.FakeProjectRepository()
    private val tasks = FakeTaskRepository()
    private val save = SaveDecisionNoteUseCase(tasks, projects)

    @Test
    fun projectNoteRetainsOptionsAndMovesAndCancelsTheSameLinkedReview() = runBlocking {
        val projectId = projects.insertProject(Project(title = "Teslim", categoryId = 7))
        val date = today.plusDays(2)
        val note = DecisionNote(options = "A veya B", rationale = "A daha hızlı", reviewDate = date)
        val request = request(note = note, projectId = projectId).copy(creationId = "new-note")
        val created = save(request, today, reviewTime)
        val reminder = requireNotNull(created.reviewToSchedule)

        assertEquals(LifeItemKind.NOTE, created.source.kind)
        assertEquals(projectId, created.source.projectId)
        assertEquals(note.copy(reviewTaskId = reminder.id, creationId = "new-note"), created.source.decisionNote)
        assertEquals(created.source, save(request, today, reviewTime).source)
        assertEquals(2, tasks.getAllTasks().size)
        assertEquals(created.source.id, reminder.decisionSourceId)
        assertEquals(date, reminder.date)
        assertEquals(reviewTime, reminder.notificationTime)
        assertTrue(reminder.hasNotification)
        assertNull(created.source.date)

        val move = request.copy(
            sourceId = created.source.id,
            expected = created.source.decisionNote,
            note = note.copy(reviewDate = date.plusDays(1)),
        )
        val moved = save(move, today, reviewTime)
        assertEquals(reminder.id, moved.reviewToSchedule?.id)
        assertEquals(date.plusDays(1), tasks.getTaskById(reminder.id)?.date)
        val removed = save(move.copy(expected = moved.source.decisionNote, note = note.copy(reviewDate = null)), today, reviewTime)
        assertEquals(reminder.id, removed.reviewToCancel)
        assertTrue(requireNotNull(tasks.getTaskById(reminder.id)).isInTrash)
        assertNull(removed.source.decisionNote?.reviewTaskId)
    }

    @Test
    fun settingAnotherReviewDatePreservesCompletedReview() = runBlocking {
        val projectId = projects.insertProject(Project(title = "Teslim", categoryId = 7))
        val note = DecisionNote(reviewDate = today.plusDays(1))
        val request = request(note = note, projectId = projectId)
        val created = save(request, today, reviewTime)
        val completed = requireNotNull(created.reviewToSchedule).copy(isCompleted = true)
        tasks.updateTask(completed)

        val next = save(
            request.copy(
                sourceId = created.source.id,
                expected = created.source.decisionNote,
                note = note.copy(reviewDate = today.plusWeeks(1)),
            ),
            today,
            reviewTime,
        )
        assertEquals(completed, tasks.getTaskById(completed.id))
        assertEquals(today.plusWeeks(1), next.reviewToSchedule?.date)
        assertTrue(next.reviewToSchedule?.id != completed.id)
    }

    @Test
    fun meetingCreatesOnlySelectedDecisionsAndRetryKeepsOneTask() = runBlocking {
        val event = tasks.insertTask(
            Task(title = "Toplantı", categoryId = 7, projectId = 2, kind = LifeItemKind.EVENT, isPrivate = true),
        )
        val first = DecisionEntry("a", "Taslağı hazırla", "Deniz")
        val second = DecisionEntry("b", "Konuyu araştır", "Ece")
        val note = DecisionNote(agenda = "Teslim planı", decisions = listOf(first, second))
        val request = request(sourceId = event.id, note = note).copy(selectedDecisionIds = setOf(first.id))
        val result = save(request, today, reviewTime)
        val task = tasks.getAllTasks().single { it.id != event.id }

        assertEquals("Teslim planı", result.source.decisionNote?.agenda)
        assertEquals(task.id, result.source.decisionNote?.decisions?.first()?.taskId)
        assertNull(result.source.decisionNote?.decisions?.last()?.taskId)
        assertEquals(first.text, task.title)
        assertEquals(first.responsible, task.description)
        assertEquals(event.id, task.decisionSourceId)
        assertEquals(event.projectId, task.projectId)
        assertTrue(task.isPrivate)
        assertNull(task.date)
        assertEquals(event, result.source.copy(decisionNote = null))

        assertTrue(runCatching { save(request, today, reviewTime) }.exceptionOrNull() is DecisionNoteConflict)
        save(request.copy(expected = result.source.decisionNote), today, reviewTime)
        assertEquals(2, tasks.getAllTasks().size)
    }

    @Test
    fun failedMeetingSaveRollsBackGeneratedTaskAndCanBeRetried() = runBlocking {
        var fail = true
        val transactionalTasks = object : FakeTaskRepository() {
            override suspend fun <T> withTaskTransaction(block: suspend () -> T): T {
                val before = tasks.toList()
                try {
                    return block()
                } catch (failure: Exception) {
                    tasks.clear()
                    tasks.addAll(before)
                    throw failure
                }
            }

            override suspend fun updateTask(task: Task) {
                check(!fail)
                super.updateTask(task)
            }
        }
        val event = transactionalTasks.insertTask(Task(title = "Toplantı", categoryId = 1, kind = LifeItemKind.EVENT))
        val request = request(event.id, DecisionNote(decisions = listOf(DecisionEntry("a", "Ara"))))
            .copy(selectedDecisionIds = setOf("a"))
        val save = SaveDecisionNoteUseCase(transactionalTasks, projects)

        assertTrue(runCatching { save(request, today, reviewTime) }.isFailure)
        assertEquals(listOf(event), transactionalTasks.getAllTasks())

        fail = false
        val result = save(request, today, reviewTime)
        assertEquals(2, transactionalTasks.getAllTasks().size)
        assertTrue(result.source.decisionNote?.decisions?.single()?.taskId != null)
    }

    private fun request(sourceId: Long? = null, note: DecisionNote, projectId: Long? = null) =
        SaveDecisionNoteRequest(sourceId, projectId, "Tedarikçi seçimi", null, note, emptySet(), "Kararı tekrar incele")
}
