package com.example.lifeos.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.example.lifeos.domain.buildTopicHistory
import com.example.lifeos.domain.FocusSessionRules
import com.example.lifeos.domain.model.FinanceBoard
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.ReceiptOcrDraft
import com.example.lifeos.domain.model.Task
import com.example.lifeos.R
import com.example.lifeos.ui.backup.BackupImportUiState
import com.example.lifeos.ui.backup.VersionedBackupUiState
import com.example.lifeos.ui.backup.BackupUserAction
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.catalog.CatalogUserAction
import com.example.lifeos.ui.finance.FinanceUserAction
import com.example.lifeos.ui.focus.FocusUiState
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.journal.JournalUserAction
import com.example.lifeos.ui.notes.NoteLinksViewModel
import com.example.lifeos.ui.notes.TopicHistoryButton
import com.example.lifeos.ui.screens.BlockedCompletionDialog
import com.example.lifeos.ui.screens.UserMessageEffect
import com.example.lifeos.ui.settings.SettingsUiState
import com.example.lifeos.ui.settings.SettingsUserAction
import com.example.lifeos.ui.TaskEditorState
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.TaskUserMessage
import java.time.ZoneId

@Composable
fun ReminderNavHost(
    uiState: TaskUiState,
    editorState: TaskEditorState,
    catalog: CatalogUiState,
    onAction: (TaskUserAction) -> Unit,
    onSaveVoiceNote: suspend (Long, String, ByteArray) -> Boolean,
    onSettingsAction: (SettingsUserAction) -> Unit,
    onBackupAction: (BackupUserAction) -> Unit,
    backupImport: BackupImportUiState,
    versionedBackup: VersionedBackupUiState,
    focusState: FocusUiState,
    focusActions: FocusActions,
    onCatalogAction: (CatalogUserAction) -> Unit,
    onFinanceAction: (FinanceUserAction) -> Unit,
    financeBoard: FinanceBoard,
    pendingReceiptDraft: ReceiptOcrDraft?,
    onJournalAction: (JournalUserAction) -> Unit,
    settingsMessage: TaskUserMessage?,
    settingsUi: SettingsUiState,
    onSettingsMessageShown: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    onOpenNotebooks: (() -> Unit)? = null,
) {
    val navigationState = rememberNavigationState(
        startRoute = TodayRoute,
        topLevelRoutes = TopLevelRoutes,
    )
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val noteLinkModel: NoteLinksViewModel = hiltViewModel()
    val noteLinks by noteLinkModel.links.collectAsStateWithLifecycle()
    val notes by noteLinkModel.notes.collectAsStateWithLifecycle()
    val notesById = remember(notes) { notes.associateBy(Task::id) }
    val openLinkedRecord: (Task) -> Unit = { task ->
        navigator.popEditorIfPresent()
        navigator.navigate(EditTaskRoute(task.id))
        onAction(TaskUserAction.ShowEditTaskDialog(task))
    }

    val topicHistory: @Composable (NoteLinkKind, Long, (Task) -> Unit) -> Unit = { kind, id, onOpen ->
        TopicHistoryButton(
            entries = {
                val recordsFlow = remember(kind, id) { noteLinkModel.observeTopicRecords(kind, id) }
                val records by recordsFlow.collectAsStateWithLifecycle(initialValue = null)
                val zone = ZoneId.systemDefault()
                remember(kind, id, records, notesById, noteLinks, catalog.attachments, zone) {
                    records?.let {
                        buildTopicHistory(kind, id, it, notesById, noteLinks, catalog.attachments, zone)
                    }
                }
            },
            onUnlink = { task, onResult -> noteLinkModel.unlinkTopicRecord(kind, id, task, onResult) },
            onOpenRecord = onOpen,
        )
    }

    val resumableFocusTaskId = focusState.session?.taskId?.takeIf { taskId ->
        uiState.activeTasks.any { it.id == taskId && FocusSessionRules.canFocus(it) }
    }
    NavHostEffects(
        uiState = uiState,
        editorState = editorState,
        resumableFocusTaskId = resumableFocusTaskId,
        navigationState = navigationState,
        navigator = navigator,
        onAction = onAction,
        onJournalAction = onJournalAction,
    )

    val taskLinks = catalog.taskLinks(uiState.activeTasks)

    val homeNavigation = HomeScreenNavigation(
        onResumeFocus = resumableFocusTaskId?.let { taskId ->
            { navigator.navigate(FocusRoute(taskId)) }
        },
        onOpenSearch = dropUnlessResumed { navigator.navigate(SearchRoute) },
        onOpenSettings = dropUnlessResumed { navigator.navigate(SettingsRoute) },
        onOpenBackup = dropUnlessResumed { navigator.navigate(BackupRoute) },
        onOpenCategories = dropUnlessResumed { navigator.navigate(CategoriesRoute()) },
        onOpenPeople = dropUnlessResumed { navigator.navigate(PeopleRoute()) },
        onOpenAssets = dropUnlessResumed { navigator.navigate(AssetsRoute()) },
        onOpenProjects = dropUnlessResumed { navigator.navigate(ProjectsRoute()) },
        onOpenGoals = dropUnlessResumed { navigator.navigate(GoalsRoute()) },
        onOpenAddTask = dropUnlessResumed {
            onAction(TaskUserAction.ShowTaskEditor)
        },
        onOpenAddKind = { kind: LifeItemKind ->
            onAction(TaskUserAction.ShowTaskEditorForKind(kind))
        },
        onOpenEditTask = { task ->
            onAction(TaskUserAction.ShowEditTaskDialog(task))
        },
    ) { task ->
        navigator.navigate(FocusRoute(resumableFocusTaskId ?: task.id))
    }
    val moreNavigation = MoreScreenNavigation(
        onOpenSettings = homeNavigation.onOpenSettings,
        onOpenBackup = homeNavigation.onOpenBackup,
        onOpenTrash = dropUnlessResumed { navigator.navigate(TrashRoute) },
        onOpenTemplates = dropUnlessResumed { navigator.navigate(TemplatesRoute) },
        onOpenCategories = homeNavigation.onOpenCategories,
        onOpenPeople = homeNavigation.onOpenPeople,
        onOpenAssets = homeNavigation.onOpenAssets,
        onOpenFinance = dropUnlessResumed { navigator.navigate(FinanceRoute) },
        onOpenSharedLists = dropUnlessResumed { navigator.navigate(SharedListsRoute) },
        onOpenProjects = homeNavigation.onOpenProjects,
        onOpenGoals = homeNavigation.onOpenGoals,
        onOpenPlaces = dropUnlessResumed { navigator.navigate(PlacesRoute()) },
    )

    val entryProvider: (NavKey) -> NavEntry<NavKey> = entryProvider {
        planEntries(
            uiState = uiState,
            catalog = catalog,
            navigationState = navigationState,
            navigator = navigator,
            homeNavigation = homeNavigation,
            snackbarHostState = snackbarHostState,
            onAction = onAction,
            onSettingsAction = onSettingsAction,
            onCatalogAction = onCatalogAction,
            onJournalAction = onJournalAction,
            onOpenNotebooks = onOpenNotebooks,
        )
        editorEntries(
            uiState = uiState,
            editorState = editorState,
            catalog = catalog,
            navigationState = navigationState,
            navigator = navigator,
            noteLinkModel = noteLinkModel,
            noteLinks = noteLinks,
            notes = notes,
            notesById = notesById,
            openLinkedRecord = openLinkedRecord,
            onAction = onAction,
            onSaveVoiceNote = onSaveVoiceNote,
        )
        catalogEntries(
            uiState = uiState,
            catalog = catalog,
            taskLinks = taskLinks,
            navigator = navigator,
            noteLinks = noteLinks,
            notesById = notesById,
            openLinkedRecord = openLinkedRecord,
            topicHistory = topicHistory,
            onAction = onAction,
            onCatalogAction = onCatalogAction,
            onSettingsAction = onSettingsAction,
        )
        financeEntries(
            financeBoard = financeBoard,
            pendingReceiptDraft = pendingReceiptDraft,
            navigator = navigator,
            onAction = onAction,
            onCatalogAction = onCatalogAction,
            onFinanceAction = onFinanceAction,
        )
        settingsEntries(
            uiState = uiState,
            catalog = catalog,
            navigator = navigator,
            homeNavigation = homeNavigation,
            moreNavigation = moreNavigation,
            settingsUi = settingsUi,
            backupImport = backupImport,
            versionedBackup = versionedBackup,
            onSettingsAction = onSettingsAction,
            onBackupAction = onBackupAction,
        )
        focusEntries(
            uiState = uiState,
            focusState = focusState,
            focusActions = focusActions,
            navigator = navigator,
            onAction = onAction,
        )
    }

    NavigationSuiteScaffold(
        modifier = modifier,
        navigationSuiteItems = {
            TopLevelNavItems.forEach { item ->
                val selected = navigationState.topLevelRoute == item.route
                item(
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = stringResource(item.labelRes),
                        )
                    },
                    label = { Text(stringResource(item.labelRes)) },
                    selected = selected,
                    onClick = {
                        if (navigationState.currentKey() == BackupRoute) {
                            onBackupAction(BackupUserAction.CancelBackupRestore)
                        }
                        navigator.navigate(item.route)
                        onAction(TaskUserAction.SetHomeTab(item.homeTab))
                    },
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        val settingsSnackbarHostState = remember { SnackbarHostState() }
        UserMessageEffect(
            userMessage = settingsMessage,
            snackbarHostState = settingsSnackbarHostState,
            onMessageShown = onSettingsMessageShown,
        )
        val currentRoute = navigationState.currentKey()
        val previousRoute = (navigationState.topLevelRoute as? AppRoute)?.let { top ->
            navigationState.backStacks[top]?.dropLast(1)?.lastOrNull()
        }
        val isProjectFlow = currentRoute is ProjectsRoute ||
            (currentRoute.isTaskEditor() && previousRoute is ProjectsRoute)
        val projectSnackbar = remember { SnackbarHostState() }
        val isSearch = currentRoute == SearchRoute
        if (isProjectFlow || isSearch) {
            UserMessageEffect(
                userMessage = uiState.userMessage,
                snackbarHostState = if (isSearch) snackbarHostState else projectSnackbar,
                onMessageShown = { onAction(TaskUserAction.UserMessageShown) },
                onUndoPlanBlockMove = { onAction(TaskUserAction.UndoPlanBlockMove(it)) },
                onUndoDelete = { onAction(TaskUserAction.UndoDelete) },
                onDiscardUndoDelete = { onAction(TaskUserAction.DiscardUndoDelete) },
            )
            if (isProjectFlow) BlockedCompletionDialog(uiState.pendingBlockedCompletion, onAction)
        }
        val cycle = uiState.userMessage as? TaskUserMessage.PrerequisiteCycle
        if (cycle != null) {
            val dismiss = { onAction(TaskUserAction.UserMessageShown) }
            AlertDialog(
                onDismissRequest = dismiss,
                title = { Text(stringResource(R.string.prerequisite_cycle_title)) },
                text = {
                    Text(stringResource(R.string.prerequisite_cycle, cycle.taskTitle, cycle.prerequisiteTitle))
                },
                confirmButton = {
                    TextButton(onClick = dismiss) { Text(stringResource(R.string.prerequisite_cycle_edit)) }
                },
            )
        }
        Box(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                entries = navigationState.toDecoratedEntries(entryProvider),
            ) {
                val previousRoute = navigationState.currentKey()
                if (previousRoute == BackupRoute) {
                    onBackupAction(BackupUserAction.CancelBackupRestore)
                    onSettingsAction(SettingsUserAction.CancelSyncPullPreview)
                }
                val leavingEditor = previousRoute.isTaskEditor()
                navigator.goBack()
                if (leavingEditor) {
                    onAction(TaskUserAction.HideTaskEditor)
                }
            }
            if (isProjectFlow) {
                SnackbarHost(
                    hostState = projectSnackbar,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
            SnackbarHost(
                hostState = settingsSnackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

private data class TopLevelNavItem(
    val route: AppRoute,
    val homeTab: HomeTab,
    val icon: ImageVector,
    val labelRes: Int,
)

private val TopLevelNavItems = listOf(
    TopLevelNavItem(
        route = TodayRoute,
        homeTab = HomeTab.TODAY,
        icon = Icons.Outlined.Today,
        labelRes = R.string.tab_today,
    ),
    TopLevelNavItem(
        route = CalendarRoute,
        homeTab = HomeTab.CALENDAR,
        icon = Icons.Outlined.CalendarMonth,
        labelRes = R.string.tab_calendar,
    ),
    TopLevelNavItem(
        route = AreasRoute,
        homeTab = HomeTab.AREAS,
        icon = Icons.Outlined.GridView,
        labelRes = R.string.tab_areas,
    ),
    TopLevelNavItem(
        route = MoreRoute,
        homeTab = HomeTab.MORE,
        icon = Icons.Outlined.MoreHoriz,
        labelRes = R.string.tab_more,
    ),
)
