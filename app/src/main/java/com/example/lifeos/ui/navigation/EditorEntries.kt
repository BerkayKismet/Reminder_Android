package com.example.lifeos.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.R
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.notes.NoteLinksViewModel
import com.example.lifeos.ui.notes.NoteLinkTools
import com.example.lifeos.ui.notes.NoteTarget
import com.example.lifeos.ui.screens.AddTaskScreen
import com.example.lifeos.ui.screens.DecisionNoteDialog
import com.example.lifeos.ui.screens.SplitTaskWorkDialog
import com.example.lifeos.ui.TaskEditorState
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import java.time.LocalDate

/** Seçili gün yalnız Plan'da görünür; diğer sekmelerden eklenen öğe bugüne yazılır. */
internal fun newItemDate(topLevelRoute: NavKey, selectedDate: LocalDate, today: LocalDate): LocalDate =
    if (topLevelRoute == CalendarRoute) selectedDate else today

internal fun EntryProviderScope<NavKey>.editorEntries(
    uiState: TaskUiState,
    editorState: TaskEditorState,
    catalog: CatalogUiState,
    navigationState: NavigationState,
    navigator: Navigator,
    noteLinkModel: NoteLinksViewModel,
    noteLinks: List<NoteLink>,
    notes: List<Task>,
    notesById: Map<Long, Task>,
    openLinkedRecord: (Task) -> Unit,
    onAction: (TaskUserAction) -> Unit,
    onSaveVoiceNote: suspend (Long, String, ByteArray) -> Boolean,
) {
    entry<AddTaskRoute> {
        AddTaskScreen(
            onBack = dropUnlessResumed {
                navigator.goBack()
                onAction(TaskUserAction.HideTaskEditor)
            },
            onSaveTask = { onAction(TaskUserAction.AddTask(it)) },
            categories = catalog.categories,
            people = catalog.people,
            assets = catalog.assets,
            sharedLists = catalog.sharedLists,
            projects = catalog.projects,
            places = catalog.places,
            linkableTasks = uiState.activeTasks,
            templates = uiState.templates,
            onSaveTemplate = { name, form ->
                onAction(TaskUserAction.SaveTaskTemplate(name, form))
            },
            onManageTemplates = dropUnlessResumed { navigator.navigate(TemplatesRoute) },
            onManageCategories = dropUnlessResumed { navigator.navigate(CategoriesRoute()) },
            preferredKind = editorState.editorPreferredKind,
            quickAddDraft = editorState.quickAddDraft,
            shareCaptureDraft = editorState.shareCaptureDraft,
            restoredDraft = editorState.restoredDraft,
            preferences = uiState.preferences,
            initialDate = newItemDate(navigationState.topLevelRoute, uiState.selectedDate, LocalDate.now()),
            defaultNotificationTime = uiState.preferences.defaultNotificationTime,
            defaultRemindBeforeMinutes = uiState.preferences.defaultRemindBeforeMinutes,
            defaultCategoryId = uiState.preferences.defaultCategoryId,
            onSaveDraft = { onAction(TaskUserAction.SaveTaskDraft(it)) },
            onDiscardDraft = { onAction(TaskUserAction.DiscardTaskDraft) },
        )
    }
    entry<EditTaskRoute> { key ->
        val editingTask = remember(
            key.taskId,
            editorState.editingTask,
            uiState.tasksForSelectedDate,
            uiState.todayHub,
        ) {
            editorState.editingTask?.takeIf { it.id == key.taskId }
                ?: uiState.tasksForSelectedDate.find { it.id == key.taskId }
                ?: uiState.upcomingTasks.find { it.id == key.taskId }
                ?: uiState.overdueTasks.find { it.id == key.taskId }
                ?: uiState.todayHub.contextReminders.find { it.id == key.taskId }
                ?: uiState.activeTasks.find { it.id == key.taskId }
        }
        val currentRecord = uiState.activeTasks.find { it.id == key.taskId }
            ?: notesById[key.taskId] ?: editingTask
        val targets = remember(notes, uiState.activeTasks, catalog.people, catalog.assets, catalog.projects) {
            notes.map { NoteTarget(NoteLinkKind.NOTE, it.id, it.title) } +
                uiState.activeTasks.filter { it.kind == LifeItemKind.TASK }
                    .map { NoteTarget(NoteLinkKind.TASK, it.id, it.title) } +
                catalog.people.map { NoteTarget(NoteLinkKind.PERSON, it.id, it.displayName) } +
                catalog.assets.map { NoteTarget(NoteLinkKind.ASSET, it.id, it.displayName) } +
                catalog.projects.map { NoteTarget(NoteLinkKind.PROJECT, it.id, it.title) }
        }
        var showDecisionNote by rememberSaveable(key.taskId) { mutableStateOf(false) }
        var showSplitWork by rememberSaveable(key.taskId) { mutableStateOf(false) }
        val workParts = uiState.activeTasks.filter { it.workPartSourceId == key.taskId }
        val openRelated = openLinkedRecord
        AddTaskScreen(
            onBack = dropUnlessResumed {
                navigator.goBack()
                onAction(TaskUserAction.HideTaskEditor)
            },
            onSaveTask = { onAction(TaskUserAction.UpdateTask(it)) },
            recordTools = {
                val documentAssetId = currentRecord?.assetId
                if (currentRecord?.assetDateKind != null && documentAssetId != null) {
                    TextButton(onClick = {
                        navigator.popEditorIfPresent()
                        onAction(TaskUserAction.HideTaskEditor)
                        navigator.navigate(AssetsRoute(documentAssetId))
                    }) {
                        Text(stringResource(R.string.asset_open_documents))
                    }
                }
                if (currentRecord != null) {
                    NoteLinkTools(
                        currentRecord, noteLinks, targets, uiState.activeTasks, noteLinkModel,
                    ) { target ->
                        when (target.kind) {
                            NoteLinkKind.NOTE -> notesById[target.id]?.let(openRelated)
                            NoteLinkKind.TASK -> uiState.activeTasks.find { it.id == target.id }?.let(openRelated)
                            NoteLinkKind.PERSON, NoteLinkKind.ASSET, NoteLinkKind.PROJECT -> {
                                navigator.popEditorIfPresent()
                                onAction(TaskUserAction.HideTaskEditor)
                                navigator.navigate(when (target.kind) {
                                    NoteLinkKind.PERSON -> PeopleRoute(target.id)
                                    NoteLinkKind.ASSET -> AssetsRoute(target.id)
                                    else -> ProjectsRoute(target.id)
                                })
                            }
                        }
                    }
                }
                if (currentRecord != null && workParts.isEmpty() && TaskPlanningRules.canSplit(currentRecord)) {
                    TextButton(onClick = { showSplitWork = true }) {
                        Text(stringResource(R.string.task_planning_split))
                    }
                }
                workParts.forEach { part ->
                    TextButton(onClick = { openRelated(part) }) { Text(part.title) }
                }
                val source = currentRecord?.workPartSourceId?.let { id ->
                    uiState.activeTasks.find { it.id == id }
                }
                if (source != null) {
                    TextButton(onClick = { openRelated(source) }) {
                        Text(stringResource(R.string.task_planning_open_source))
                    }
                }
                when {
                    currentRecord?.kind == LifeItemKind.EVENT ||
                        (currentRecord?.kind == LifeItemKind.NOTE &&
                            (currentRecord.projectId != null || currentRecord.decisionNote != null)) -> {
                        TextButton(onClick = { showDecisionNote = true }) {
                            Text(stringResource(
                                if (currentRecord.kind == LifeItemKind.EVENT) R.string.meeting_note
                                else R.string.decision_note,
                            ))
                        }
                    }
                    currentRecord?.decisionSourceId != null -> {
                        val source = uiState.activeTasks.find { it.id == currentRecord.decisionSourceId }
                        if (source != null) {
                            TextButton(onClick = { openRelated(source) }) {
                                Text(stringResource(R.string.decision_open_source))
                            }
                        } else {
                            Text(stringResource(R.string.decision_source_unavailable))
                        }
                    }
                }
            },
            categories = catalog.categories,
            people = catalog.people,
            assets = catalog.assets,
            sharedLists = catalog.sharedLists,
            projects = catalog.projects,
            places = catalog.places,
            linkableTasks = uiState.activeTasks,
            templates = uiState.templates,
            onSaveTemplate = { name, form ->
                onAction(TaskUserAction.SaveTaskTemplate(name, form))
            },
            onManageTemplates = dropUnlessResumed { navigator.navigate(TemplatesRoute) },
            onManageCategories = dropUnlessResumed { navigator.navigate(CategoriesRoute()) },
            editingTask = editingTask,
            onOpenReminder = editingTask?.let { task ->
                { onAction(TaskUserAction.OpenReminder(task.id)) }
            },
            preferredKind = editingTask?.kind ?: editorState.editorPreferredKind,
            restoredDraft = editorState.restoredDraft
                ?.takeIf { it.editingTaskId == key.taskId },
            preferences = uiState.preferences,
            defaultNotificationTime = uiState.preferences.defaultNotificationTime,
            defaultRemindBeforeMinutes = uiState.preferences.defaultRemindBeforeMinutes,
            defaultCategoryId = uiState.preferences.defaultCategoryId,
            attachments = editorState.attachmentsForEditingTask
                .takeIf { editorState.editingTask?.id == key.taskId }
                .orEmpty(),
            onAddAttachment = { uri, name, mime ->
                val taskId = editingTask?.id ?: return@AddTaskScreen
                onAction(
                    TaskUserAction.AddAttachmentFromUri(
                        uri = uri,
                        displayName = name,
                        mimeType = mime,
                        taskId = taskId,
                    ),
                )
            },
            onSaveVoiceNote = { name, bytes -> onSaveVoiceNote(key.taskId, name, bytes) },
            onDeleteAttachment = { id ->
                onAction(TaskUserAction.DeleteAttachment(id))
            },
            onSaveDraft = { onAction(TaskUserAction.SaveTaskDraft(it)) },
            onDiscardDraft = { onAction(TaskUserAction.DiscardTaskDraft) },
        )
        if (showSplitWork && currentRecord != null) {
            SplitTaskWorkDialog(currentRecord, onAction, onDismiss = { showSplitWork = false })
        }
        if (showDecisionNote && currentRecord != null) {
            DecisionNoteDialog(
                source = currentRecord,
                projectId = currentRecord.projectId,
                linkedTasks = uiState.activeTasks,
                onDismiss = { showDecisionNote = false },
                onOpenTask = { task ->
                    showDecisionNote = false
                    openRelated(task)
                },
                onSave = { request, onResult -> onAction(TaskUserAction.SaveDecisionNote(request, onResult)) },
            )
        }
    }
}
