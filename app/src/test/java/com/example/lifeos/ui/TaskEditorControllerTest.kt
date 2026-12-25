package com.example.lifeos.ui

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.FakeUserPreferencesRepository
import com.example.lifeos.domain.LifeReviewItem
import com.example.lifeos.domain.ShareCaptureInput
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.JournalEditorDraft
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.EditorDraftRepository
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskEditorControllerTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val task = Task(id = 5, title = "Fatura", categoryId = 1, kind = LifeItemKind.REMINDER)
    private val drafts = FakeDrafts()
    private var staged: ShareCaptureStageResult? = null
    private val messages = mutableListOf<TaskUserMessage>()
    private var reviewReturns = 0
    private val controller = TaskEditorController(
        taskRepository = FakeTaskRepository().apply { tasks += task },
        editorDraftRepository = drafts,
        userPreferencesRepository = FakeUserPreferencesRepository(
            UserPreferences(defaultNotificationTime = LocalTime.of(8, 15)),
        ),
        scope = scope,
        observeAttachments = { flowOf(emptyList()) },
        stageIncomingShare = { staged },
        showUserMessage = messages::add,
        returnToLifeReview = { reviewReturns++ },
    )

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun newEditorRestoresOnlyItsOwnDraft() {
        val draft = TaskEditorDraft(title = "Yarım")
        controller.saveTaskDraft(draft)
        controller.showTaskEditor()
        assertTrue(controller.state.value.showTaskEditor)
        assertEquals(draft, controller.state.value.restoredDraft)

        controller.showEditTaskDialog(task)
        assertEquals(task, controller.state.value.editingTask)
        assertEquals(LifeItemKind.REMINDER, controller.state.value.editorPreferredKind)
        assertNull(controller.state.value.restoredDraft)

        val quick = QuickAddDraft("Süt al", LocalDate.of(2026, 8, 3), null)
        controller.showTaskEditor(quick)
        assertEquals(quick, controller.state.value.quickAddDraft)
        assertNull(controller.state.value.restoredDraft)
    }

    @Test
    fun editorReopensEditedTaskDraftAndDiscardClearsIt() {
        val draft = TaskEditorDraft(editingTaskId = 5, title = "Fatura öde")
        controller.saveTaskDraft(draft)
        controller.showEditTaskDialog(task)
        assertEquals(task, controller.state.value.editingTask)
        assertEquals(draft, controller.state.value.restoredDraft)

        controller.discardTaskDraft()
        assertNull(controller.state.value.restoredDraft)
        assertNull(drafts.taskDraft.value)
    }

    @Test
    fun emptyDraftReplacesSavedDraft() {
        controller.saveTaskDraft(TaskEditorDraft(title = "Yarım"))
        controller.saveTaskDraft(TaskEditorDraft())
        controller.showTaskEditor()

        assertNull(drafts.taskDraft.value)
        assertNull(controller.state.value.restoredDraft)
    }

    @Test
    fun shareFailureLeavesEditorClosedAndCanBeRetried() {
        controller.captureIncomingShare(ShareCaptureInput())
        assertFalse(controller.state.value.showTaskEditor)

        val draft = ShareCaptureEditorDraft("Bağlantı", "")
        staged = ShareCaptureStageResult(draft, droppedUnreadable = true)
        controller.captureIncomingShare(ShareCaptureInput())
        assertEquals(draft, controller.state.value.shareCaptureDraft)
        assertEquals(listOf<TaskUserMessage>(TaskUserMessage.ShareAttachmentUnreadable), messages)
    }

    @Test
    fun reviewEditorReturnsToReviewOnce() = runBlocking {
        controller.openLifeReviewItem(
            LifeReviewItem.ProjectWithoutNextStep(Project(id = 3, title = "Taşınma", categoryId = 2)),
        )
        val restored = controller.state.value.restoredDraft
        assertTrue(controller.state.value.openedFromLifeReview)
        assertEquals(3L, restored?.projectId)
        assertEquals(GtdStatus.NEXT, restored?.gtdStatus)
        assertEquals(LocalTime.of(8, 15), restored?.notificationTime)

        controller.hideTaskEditor()
        assertEquals(TaskEditorState(), controller.state.value)
        controller.hideTaskEditor()
        assertEquals(1, reviewReturns)
    }

    @Test
    fun savingKeepsPreferredKind() {
        controller.showTaskEditorForKind(LifeItemKind.NOTE)
        controller.hideTaskEditor(resetPreferredKind = false)
        assertEquals(LifeItemKind.NOTE, controller.state.value.editorPreferredKind)

        controller.hideTaskEditor()
        assertEquals(LifeItemKind.TASK, controller.state.value.editorPreferredKind)
    }

    private class FakeDrafts : EditorDraftRepository {
        override val taskDraft = MutableStateFlow<TaskEditorDraft?>(null)
        override val journalDraft = MutableStateFlow<JournalEditorDraft?>(null)
        override suspend fun saveTaskDraft(draft: TaskEditorDraft) {
            taskDraft.value = draft
        }

        override suspend fun clearTaskDraft() {
            taskDraft.value = null
        }

        override suspend fun saveJournalDraft(draft: JournalEditorDraft) = Unit
        override suspend fun clearJournalDraft() = Unit
    }
}
