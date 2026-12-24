package com.example.lifeos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.catalog.CatalogTaskLinks
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.catalog.CatalogUserAction
import com.example.lifeos.ui.catalog.ProjectPlanningViewModel
import com.example.lifeos.ui.notes.backlinks
import com.example.lifeos.ui.screens.AssetsScreen
import com.example.lifeos.ui.screens.CategoryManagementScreen
import com.example.lifeos.ui.screens.GoalsScreen
import com.example.lifeos.ui.screens.PeopleScreen
import com.example.lifeos.ui.screens.PlacesScreen
import com.example.lifeos.ui.screens.ProjectsScreen
import com.example.lifeos.ui.screens.ProjectTasksScreen
import com.example.lifeos.ui.screens.SharedListsScreen
import com.example.lifeos.ui.settings.SettingsUserAction
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction

internal fun EntryProviderScope<NavKey>.catalogEntries(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    taskLinks: CatalogTaskLinks,
    navigator: Navigator,
    noteLinks: List<NoteLink>,
    notesById: Map<Long, Task>,
    openLinkedRecord: (Task) -> Unit,
    topicHistory: @Composable (NoteLinkKind, Long, (Task) -> Unit) -> Unit,
    onAction: (TaskUserAction) -> Unit,
    onCatalogAction: (CatalogUserAction) -> Unit,
    onSettingsAction: (SettingsUserAction) -> Unit,
) {
    entry<CategoriesRoute> { key ->
        CategoryManagementScreen(
            categories = key.recordId?.let { id -> catalog.categories.filter { it.id == id } }
                ?: catalog.categories,
            onBack = dropUnlessResumed { navigator.goBack() },
            onAddCategory = { onCatalogAction(CatalogUserAction.AddCategory(it)) },
            onEditCategory = { onCatalogAction(CatalogUserAction.UpdateCategory(it)) },
            onDeleteCategory = { onCatalogAction(CatalogUserAction.DeleteCategory(it)) },
        )
    }
    entry<PeopleRoute> { key ->
        PeopleScreen(
            people = key.recordId?.let { id -> catalog.people.filter { it.id == id } }
                ?: catalog.people,
            linkedTasksByPersonId = taskLinks.byPersonId,
            linkedNotes = { noteLinks.backlinks(NoteLinkKind.PERSON, it, notesById) },
            topicHistory = { id, onOpen -> topicHistory(NoteLinkKind.PERSON, id, onOpen) },
            linkedAttachments = { ownerId -> catalog.attachments.filter { it.personId == ownerId } },
            onOpenNote = openLinkedRecord,
            lastImportBatchId = catalog.lastImportBatchId,
            mergeCandidates = catalog.mergeCandidates,
            initialRecordId = key.recordId,
            onBack = dropUnlessResumed { navigator.goBack() },
            onUpsertPerson = { onCatalogAction(CatalogUserAction.UpsertPerson(it)) },
            onArchivePerson = { onCatalogAction(CatalogUserAction.ArchivePerson(it)) },
            onMarkContacted = { onCatalogAction(CatalogUserAction.MarkPersonContacted(it)) },
            onPersonHistoryAction = onCatalogAction,
            onCompleteCommitment = { onAction(TaskUserAction.UpdateTaskCompletion(it, isCompleted = true)) },
            onImportContacts = { onCatalogAction(CatalogUserAction.ImportContacts) },
            onUndoContactsImport = {
                onCatalogAction(CatalogUserAction.UndoContactsImport(it))
            },
            onMergePeople = { keepId, discardId ->
                onCatalogAction(CatalogUserAction.MergePeople(keepId, discardId))
            },
            onDismissMergeCandidates = {
                onCatalogAction(CatalogUserAction.DismissContactsMergeCandidates)
            },
            onOpenTask = { task -> onAction(TaskUserAction.ShowEditTaskDialog(task)) },
        )
    }
    entry<AssetsRoute> { key ->
        AssetsScreen(
            assets = catalog.assets,
            linkedTasksByAssetId = taskLinks.byAssetId,
            linkedNotes = { noteLinks.backlinks(NoteLinkKind.ASSET, it, notesById) },
            topicHistory = { id, onOpen -> topicHistory(NoteLinkKind.ASSET, id, onOpen) },
            linkedAttachments = { ownerId -> catalog.attachments.filter { it.assetId == ownerId } },
            onAddPhoto = { id, uri ->
                onAction(TaskUserAction.AddAttachmentFromUri(uri = uri, assetId = id))
            },
            onOpenNote = openLinkedRecord,
            initialRecordId = key.recordId,
            onSetDate = { id, kind, date, days, onResult ->
                onCatalogAction(CatalogUserAction.SetAssetDate(id, kind, date, days, onResult))
            },
            sharedLists = catalog.sharedLists,
            onCreateCareTasks = { id, templates, listId, newListName, onResult ->
                onCatalogAction(
                    CatalogUserAction.CreateCareTasks(id, templates, listId, newListName, onResult),
                )
            },
            onMaintenanceChange = { id, change, onResult ->
                onCatalogAction(CatalogUserAction.UpdateMaintenance(id, change, onResult))
            },
            onBack = dropUnlessResumed { navigator.goBack() },
            onUpsertAsset = { onCatalogAction(CatalogUserAction.UpsertAsset(it)) },
            onArchiveAsset = { onCatalogAction(CatalogUserAction.ArchiveAsset(it)) },
            onCreateMaintenanceReminder = {
                onCatalogAction(CatalogUserAction.CreateMaintenanceReminder(it))
            },
            onCreateBillReminder = { title, assetId ->
                onCatalogAction(CatalogUserAction.CreateBillReminder(title, assetId))
            },
            onOpenTask = { task -> onAction(TaskUserAction.ShowEditTaskDialog(task)) },
        )
    }
    entry<SharedListsRoute> {
        SharedListsScreen(
            packageViewModel = hiltViewModel(),
            sharedLists = catalog.sharedLists,
            linkedTasksBySharedListId = taskLinks.bySharedListId,
            onCompleteBy = { id, member ->
                onAction(TaskUserAction.UpdateTaskCompletion(id, isCompleted = true, completedBy = member))
            },
            onSetCompletionMember = { id, member ->
                onCatalogAction(CatalogUserAction.SetSharedCompletionMember(id, member))
            },
            onShoppingComplete = { id, checked ->
                onAction(TaskUserAction.UpdateTaskCompletion(id, checked))
            },
            familyBoard = catalog.familyBoard,
            syncOptInEnabled = uiState.preferences.syncOptInEnabled,
            lastG1SyncAtEpochMillis = uiState.preferences.lastG1SyncAtEpochMillis,
            onBack = dropUnlessResumed { navigator.goBack() },
            onCreateList = { name, template ->
                onCatalogAction(CatalogUserAction.CreateSharedList(name, template))
            },
            onJoinByCode = { code ->
                onCatalogAction(CatalogUserAction.JoinSharedList(code))
            },
            onArchiveList = { onCatalogAction(CatalogUserAction.ArchiveSharedList(it)) },
            onRenewInvite = {
                onCatalogAction(CatalogUserAction.RenewSharedListInvite(it))
            },
            onOpenTask = { task -> onAction(TaskUserAction.ShowEditTaskDialog(task)) },
        )
    }
    entry<ProjectsRoute> { key ->
        val project = catalog.projects.find { it.id == key.recordId }
        val onBack = dropUnlessResumed { navigator.goBack() }
        if (project == null) {
            ProjectsScreen(
                projects = if (key.recordId == null) catalog.projects else emptyList(),
                categories = catalog.categories,
                onBack = onBack,
                onUpsertProject = { onCatalogAction(CatalogUserAction.UpsertProject(it)) },
                onArchiveProject = { onCatalogAction(CatalogUserAction.ArchiveProject(it)) },
                onOpenProject = { navigator.navigate(ProjectsRoute(it.id)) },
            )
        } else {
            val planning: ProjectPlanningViewModel = hiltViewModel()
            ProjectTasksScreen(
                project = project,
                linkedNotes = noteLinks.backlinks(NoteLinkKind.PROJECT, project.id, notesById),
                historyContent = { topicHistory(NoteLinkKind.PROJECT, project.id, openLinkedRecord) },
                attachments = catalog.attachments.filter { it.projectId == project.id },
                onOpenNote = openLinkedRecord,
                planning = planning,
                onOpenProject = { navigator.navigate(ProjectsRoute(it)) },
                tasks = taskLinks.byProjectId[project.id].orEmpty(),
                linkableTasks = uiState.activeTasks,
                people = catalog.people,
                onBack = onBack,
                onAddWaiting = { onAction(TaskUserAction.ShowProjectWaitingEditor(project)) },
                onSaveDecisionNote = { request, onResult ->
                    onAction(TaskUserAction.SaveDecisionNote(request, onResult))
                },
                onOpenTask = { onAction(TaskUserAction.ShowEditTaskDialog(it)) },
                onMoveTask = { taskId, column, resolveResponse ->
                    onAction(TaskUserAction.MoveProjectTask(project.id, taskId, column, resolveResponse))
                },
            )
        }
    }
    entry<GoalsRoute> { key ->
        GoalsScreen(
            goals = key.recordId?.let { id -> catalog.goals.filter { it.id == id } }
                ?: catalog.goals,
            categories = catalog.categories,
            projects = catalog.projects,
            habits = uiState.activeTasks.filter { it.kind == LifeItemKind.HABIT },
            activeTasks = uiState.activeTasks,
            habitCompletions = catalog.habitCompletions,
            onBack = dropUnlessResumed { navigator.goBack() },
            onUpsertGoal = { goal, expected, onResult ->
                onCatalogAction(CatalogUserAction.UpsertGoal(goal, expected, onResult))
            },
            onArchiveGoal = { onCatalogAction(CatalogUserAction.ArchiveGoal(it)) },
        )
    }
    entry<PlacesRoute> { route ->
        PlacesScreen(
            places = catalog.places,
            selectedPlaceKey = route.placeKey,
            activeTasks = uiState.activeTasks,
            onClearCoordinates = { key ->
                when (key) {
                    SavedPlaceKeys.HOME -> onSettingsAction(SettingsUserAction.ClearHomeLocation)
                    SavedPlaceKeys.WORK -> onSettingsAction(SettingsUserAction.ClearWorkLocation)
                    else -> Unit
                }
            },
            onBack = dropUnlessResumed { navigator.goBack() },
            onUpsertPlace = { onCatalogAction(CatalogUserAction.UpsertPlace(it)) },
            onArchivePlace = { onCatalogAction(CatalogUserAction.ArchivePlace(it)) },
            onCaptureCoordinates = { key ->
                onCatalogAction(CatalogUserAction.SavePlaceCoordinates(placeKey = key))
            },
        )
    }
}
