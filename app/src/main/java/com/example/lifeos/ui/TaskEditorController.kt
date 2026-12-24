package com.example.lifeos.ui

import com.example.lifeos.domain.EditorDraftRules
import com.example.lifeos.domain.LifeReviewItem
import com.example.lifeos.domain.ShareCaptureInput
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.repository.EditorDraftRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Görev editörünün açılışı, kapanışı ve yerel taslağı. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TaskEditorController(
    private val taskRepository: TaskRepository,
    private val editorDraftRepository: EditorDraftRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val scope: CoroutineScope,
    observeAttachments: (Long) -> Flow<List<Attachment>>,
    private val stageIncomingShare: suspend (ShareCaptureInput) -> ShareCaptureStageResult?,
    private val showUserMessage: (TaskUserMessage) -> Unit,
    private val returnToLifeReview: () -> Unit,
) {
    private val editor = MutableStateFlow(TaskEditorState())

    /** Eklerden bağımsız anlık değer. */
    val current: TaskEditorState get() = editor.value

    val state: StateFlow<TaskEditorState> = editor
        .flatMapLatest { state ->
            val taskId = state.editingTask?.id ?: return@flatMapLatest flowOf(state)
            observeAttachments(taskId)
                .map { state.copy(attachmentsForEditingTask = it) }
                .onStart { emit(state) }
        }
        .stateIn(scope, SharingStarted.Eagerly, TaskEditorState())

    fun showTaskEditor(draft: QuickAddDraft? = null) {
        scope.launch {
            val restored = matchingTaskDraft(editingTaskId = null)
                .takeIf { draft == null }
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = null,
                    editorPreferredKind = LifeItemKind.TASK,
                    quickAddDraft = draft,
                    restoredDraft = restored,
                    shareCaptureDraft = null,
                )
            }
        }
    }

    fun captureIncomingShare(input: ShareCaptureInput) {
        scope.launch {
            val staged = stageIncomingShare(input) ?: return@launch
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = null,
                    editorPreferredKind = LifeItemKind.TASK,
                    quickAddDraft = null,
                    restoredDraft = null,
                    shareCaptureDraft = staged.draft,
                )
            }
            if (staged.droppedUnreadable) {
                showUserMessage(TaskUserMessage.ShareAttachmentUnreadable)
            }
        }
    }

    suspend fun openProjectTaskEditor(
        project: Project,
        status: GtdStatus,
        fromReview: Boolean = false,
    ) {
        val draft = matchingTaskDraft(editingTaskId = null)?.takeIf {
            it.projectId == project.id && it.gtdStatus == status
        } ?: userPreferencesRepository.preferencesFlow.first().let { preferences ->
            TaskEditorDraft(
                projectId = project.id,
                categoryId = project.categoryId,
                gtdStatus = status,
                notificationTime = preferences.defaultNotificationTime,
            )
        }
        editor.update {
            it.copy(
                showTaskEditor = true,
                openedFromLifeReview = fromReview,
                editingTask = null,
                editorPreferredKind = draft.kind,
                quickAddDraft = null,
                restoredDraft = draft,
                shareCaptureDraft = null,
            )
        }
    }

    fun showTaskEditorForKind(kind: LifeItemKind) {
        scope.launch {
            val restored = matchingTaskDraft(editingTaskId = null)
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = null,
                    editorPreferredKind = kind,
                    quickAddDraft = null,
                    restoredDraft = restored,
                    shareCaptureDraft = null,
                )
            }
        }
    }

    fun showEditTaskDialog(task: Task) {
        scope.launch { openEditTaskDialog(task) }
    }

    fun showTaskFromNotification(task: Task) {
        editor.update {
            it.copy(
                showTaskEditor = true,
                editingTask = task,
            )
        }
    }

    suspend fun openLifeReviewItem(item: LifeReviewItem) {
        when (item) {
            is LifeReviewItem.ProjectWithoutNextStep ->
                openProjectTaskEditor(item.project, GtdStatus.NEXT, fromReview = true)
            is LifeReviewItem.RescheduledTask -> openEditTaskDialog(item.task, fromReview = true)
        }
    }

    private suspend fun openEditTaskDialog(task: Task, fromReview: Boolean = false) {
        val restored = matchingTaskDraft(editingTaskId = task.id)
        editor.update {
            it.copy(
                showTaskEditor = true,
                openedFromLifeReview = fromReview,
                editingTask = task,
                editorPreferredKind = task.kind,
                quickAddDraft = null,
                restoredDraft = restored,
                shareCaptureDraft = null,
            )
        }
    }

    fun hideTaskEditor(resetPreferredKind: Boolean = true) {
        val returnToReview = editor.value.openedFromLifeReview
        editor.update {
            it.copy(
                showTaskEditor = false,
                openedFromLifeReview = false,
                editingTask = null,
                quickAddDraft = null,
                restoredDraft = null,
                shareCaptureDraft = null,
                editorPreferredKind = if (resetPreferredKind) LifeItemKind.TASK else it.editorPreferredKind,
            )
        }
        if (returnToReview) returnToLifeReview()
    }

    fun saveTaskDraft(draft: TaskEditorDraft) {
        if (!EditorDraftRules.isMeaningfulTaskDraft(draft)) {
            scope.launch { editorDraftRepository.clearTaskDraft() }
            return
        }
        scope.launch {
            editorDraftRepository.saveTaskDraft(draft)
        }
    }

    fun discardTaskDraft() {
        scope.launch {
            editorDraftRepository.clearTaskDraft()
            editor.update { it.copy(restoredDraft = null) }
        }
    }

    fun resumeTaskDraft() {
        scope.launch {
            val draft = matchingTaskDraft(editingTaskId = null)
                ?: matchingAnyTaskDraft()
                ?: return@launch
            val editing = draft.editingTaskId?.let { taskRepository.getTaskById(it) }
            editor.update {
                it.copy(
                    showTaskEditor = true,
                    editingTask = editing,
                    editorPreferredKind = draft.kind,
                    quickAddDraft = null,
                    restoredDraft = draft,
                )
            }
        }
    }

    private suspend fun matchingTaskDraft(editingTaskId: Long?): TaskEditorDraft? {
        val draft = editorDraftRepository.taskDraft.first() ?: return null
        return draft.takeIf {
            EditorDraftRules.isMeaningfulTaskDraft(it) &&
                EditorDraftRules.matchesTaskEditor(it, editingTaskId)
        }
    }

    private suspend fun matchingAnyTaskDraft(): TaskEditorDraft? =
        editorDraftRepository.taskDraft.first()?.takeIf(EditorDraftRules::isMeaningfulTaskDraft)
}
