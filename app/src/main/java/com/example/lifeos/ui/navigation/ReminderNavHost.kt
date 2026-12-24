package com.example.lifeos.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.example.lifeos.R
import com.example.lifeos.domain.FocusSessionRules
import com.example.lifeos.domain.CommandPaletteItem
import com.example.lifeos.domain.GlobalSearchHitType
import com.example.lifeos.ui.screens.SearchScreen
import com.example.lifeos.ui.screens.PlanAvailabilityDialog
import com.example.lifeos.domain.PlanInterval
import java.time.LocalDateTime
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.TaskEditorState
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.screens.AddTaskScreen
import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.ui.screens.DecisionNoteDialog
import com.example.lifeos.ui.screens.SplitTaskWorkDialog
import com.example.lifeos.ui.screens.DataSyncSection
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.ui.screens.AssetsScreen
import com.example.lifeos.ui.screens.BackupScreen
import com.example.lifeos.ui.screens.CategoryManagementScreen
import com.example.lifeos.ui.screens.FinanceBoardScreen
import com.example.lifeos.ui.screens.FocusScreen
import com.example.lifeos.ui.screens.GoalsScreen
import com.example.lifeos.ui.screens.HomeScreen
import com.example.lifeos.ui.screens.MoreScreen
import com.example.lifeos.ui.screens.TrashScreen
import com.example.lifeos.ui.screens.TemplatesScreen
import com.example.lifeos.ui.screens.StorageScreen
import com.example.lifeos.ui.trash.TrashViewModel
import com.example.lifeos.ui.templates.TemplatesViewModel
import com.example.lifeos.ui.storage.StorageViewModel
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.ui.screens.PeopleScreen
import com.example.lifeos.ui.screens.PlacesScreen
import com.example.lifeos.ui.screens.BlockedCompletionDialog
import com.example.lifeos.ui.catalog.ProjectPlanningViewModel
import com.example.lifeos.ui.screens.ProjectTasksScreen
import com.example.lifeos.ui.screens.ProjectsScreen
import com.example.lifeos.ui.screens.SettingsScreen
import com.example.lifeos.ui.screens.SharedListsScreen
import com.example.lifeos.ui.screens.UserMessageEffect
import com.example.lifeos.ui.settings.SettingsUserAction
import com.example.lifeos.ui.backup.BackupUserAction
import com.example.lifeos.ui.backup.DeviceCheckViewModel
import com.example.lifeos.ui.screens.DeviceCheckSection
import com.example.lifeos.ui.backup.BackupImportUiState
import com.example.lifeos.ui.backup.VersionedBackupUiState
import com.example.lifeos.ui.focus.FocusUiState
import com.example.lifeos.ui.catalog.CatalogUserAction
import com.example.lifeos.ui.finance.FinanceUserAction
import com.example.lifeos.ui.journal.JournalUserAction
import com.example.lifeos.ui.settings.SettingsUiState
import com.example.lifeos.domain.model.FinanceBoard
import com.example.lifeos.domain.model.ReceiptOcrDraft
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.buildTopicHistory
import com.example.lifeos.ui.notes.NoteLinkTools
import com.example.lifeos.ui.notes.NoteLinksViewModel
import com.example.lifeos.ui.notes.NoteTarget
import com.example.lifeos.ui.notes.TopicHistoryButton
import com.example.lifeos.ui.notes.backlinks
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
    onFocusStart: (Long, Int, Int, Int) -> Unit,
    onFocusPause: (Long) -> Unit,
    onFocusResume: (Long) -> Unit,
    onFocusStop: (Long) -> Unit,
    onFocusAdvancePhase: (Long) -> Unit,
    onFocusSkipBreak: (Long) -> Unit,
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

    LaunchedEffect(uiState.pendingOpenToday) {
        if (uiState.pendingOpenToday) {
            navigator.navigate(TodayRoute)
            onAction(TaskUserAction.SetHomeTab(HomeTab.TODAY))
            onAction(TaskUserAction.ConsumeOpenToday)
        }
    }

    val resumableFocusTaskId = focusState.session?.taskId?.takeIf { taskId ->
        uiState.activeTasks.any { it.id == taskId && FocusSessionRules.canFocus(it) }
    }
    LaunchedEffect(uiState.pendingOpenFocusTaskId) {
        val taskId = uiState.pendingOpenFocusTaskId ?: return@LaunchedEffect
        navigator.navigate(FocusRoute(resumableFocusTaskId ?: taskId))
        onAction(TaskUserAction.ConsumeOpenFocus)
    }

    LaunchedEffect(uiState.pendingOpenJournal) {
        if (uiState.pendingOpenJournal) {
            onJournalAction(JournalUserAction.Show)
            onAction(TaskUserAction.ConsumeOpenJournal)
        }
    }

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

    LaunchedEffect(editorState.showTaskEditor, editorState.editingTask?.id) {
        val editorOnTop = navigationState.currentKey().isTaskEditor()
        when {
            editorState.showTaskEditor && !editorOnTop -> {
                navigator.popEditorIfPresent()
                val target = editorState.editingTask?.id?.let(::EditTaskRoute) ?: AddTaskRoute
                if (editorState.editingTask != null && !editorState.openedFromLifeReview &&
                    navigationState.backStacks[navigationState.topLevelRoute]?.contains(SearchRoute) != true
                ) {
                    navigator.navigate(CalendarRoute)
                    onAction(TaskUserAction.SetHomeTab(HomeTab.CALENDAR))
                }
                navigator.navigate(target)
            }
            !editorState.showTaskEditor && editorOnTop -> {
                navigator.popEditorIfPresent()
            }
        }
    }

    val planContent: @Composable () -> Unit = {
        HomeScreen(
            uiState = uiState,
            catalog = catalog,
            homeTab = HomeTab.CALENDAR,
            onAction = onAction,
            onSettingsAction = onSettingsAction,
            onCatalogAction = onCatalogAction,
            onJournalAction = onJournalAction,
            snackbarHostState = snackbarHostState,
            navigation = homeNavigation,
        )
    }
    val entryProvider: (NavKey) -> NavEntry<NavKey> = entryProvider {
        entry<TodayRoute> {
            HomeScreen(
                uiState = uiState,
                catalog = catalog,
                homeTab = HomeTab.TODAY,
                onOpenNotebooks = onOpenNotebooks,
                onAction = onAction,
                onSettingsAction = onSettingsAction,
                onCatalogAction = onCatalogAction,
                onJournalAction = onJournalAction,
                snackbarHostState = snackbarHostState,
                navigation = homeNavigation,
            )
        }
        entry<CalendarRoute> { planContent() }
        entry<PlanSlotRoute> { slot ->
            planContent()
            val interval = remember(slot) {
                PlanInterval(LocalDateTime.parse(slot.start), LocalDateTime.parse(slot.end))
            }
            PlanAvailabilityDialog(
                initialDate = interval.start.toLocalDate(),
                initialDurationMinutes = slot.durationMinutes,
                selectedInterval = interval,
                workAvailability = uiState.preferences.workAvailability,
                tasks = uiState.activeTasks,
                onClose = dropUnlessResumed { navigator.goBack() },
            )
        }
        entry<AreasRoute> {
            HomeScreen(
                uiState = uiState,
                catalog = catalog,
                homeTab = HomeTab.AREAS,
                onAction = onAction,
                onSettingsAction = onSettingsAction,
                onCatalogAction = onCatalogAction,
                onJournalAction = onJournalAction,
                snackbarHostState = snackbarHostState,
                navigation = homeNavigation,
            )
        }
        entry<MoreRoute> {
            MoreScreen(
                navigation = moreNavigation,
                favorites = uiState.preferences.moreFavorites,
                onSaveFavorites = { onSettingsAction(SettingsUserAction.SetMoreFavorites(it)) },
                lastBackupAtEpochMillis = uiState.preferences.lastBackupAtEpochMillis,
            )
        }
        entry<SearchRoute> {
            val commands = mapOf(
                "settings" to (R.string.settings_menu to SettingsRoute),
                "backup" to (R.string.data_management_title to BackupRoute),
                "trash" to (R.string.trash_title to TrashRoute),
                "templates" to (R.string.templates_title to TemplatesRoute),
                "storage" to (R.string.storage_title to StorageRoute),
                "places" to (R.string.places_title to PlacesRoute()),
            )
            val commandItems = commands.map { (id, command) ->
                CommandPaletteItem(id, stringResource(command.first))
            }
            SearchScreen(
                search = { catalog.searchHits(it, uiState.activeTasks, commandItems) },
                tasks = uiState.activeTasks,
                people = catalog.people,
                workAvailability = uiState.preferences.workAvailability,
                projectTitles = remember(catalog.projects) {
                    catalog.projects.associate { it.id to it.title }
                },
                snackbarHostState = snackbarHostState,
                onMove = { move ->
                    onAction(
                        TaskUserAction.MovePlanBlock(
                            taskId = move.before.id,
                            date = requireNotNull(move.after.date),
                            time = requireNotNull(move.after.planTime),
                            expectedTask = move.before,
                        ),
                    )
                },
                onOpenWaitingTask = homeNavigation.onOpenEditTask,
                onOpenSlot = { slot, duration ->
                    if (navigationState.topLevelRoute != CalendarRoute) {
                        navigator.navigate(CalendarRoute)
                    }
                    onAction(TaskUserAction.SetHomeTab(HomeTab.CALENDAR))
                    onAction(TaskUserAction.SelectDate(slot.start.toLocalDate()))
                    navigator.navigate(PlanSlotRoute(slot.start.toString(), slot.end.toString(), duration))
                },
                onBack = dropUnlessResumed { navigator.goBack() },
                onHit = { hit ->
                    when (hit.type) {
                        GlobalSearchHitType.TASK,
                        GlobalSearchHitType.SUBTASK,
                        -> uiState.activeTasks.find { it.id == hit.id }
                            ?.let(homeNavigation.onOpenEditTask)
                        GlobalSearchHitType.PERSON -> navigator.navigate(PeopleRoute(hit.id))
                        GlobalSearchHitType.ASSET -> navigator.navigate(AssetsRoute(hit.id))
                        GlobalSearchHitType.PROJECT -> navigator.navigate(ProjectsRoute(hit.id))
                        GlobalSearchHitType.GOAL -> navigator.navigate(GoalsRoute(hit.id))
                        GlobalSearchHitType.CATEGORY -> navigator.navigate(CategoriesRoute(hit.id))
                        GlobalSearchHitType.PLACE -> {
                            val placeKey = hit.subtitle
                                ?: catalog.places.find { it.id == hit.id }?.key
                            navigator.navigate(PlacesRoute(placeKey))
                        }
                        GlobalSearchHitType.SHARED_LIST -> navigator.navigate(SharedListsRoute)
                        GlobalSearchHitType.ATTACHMENT -> {
                            val attachment = catalog.attachments.find { it.id == hit.id }
                            when {
                                attachment?.taskId != null ->
                                    uiState.activeTasks.find { it.id == attachment.taskId }
                                        ?.let(homeNavigation.onOpenEditTask)
                                attachment?.personId != null ->
                                    navigator.navigate(PeopleRoute(attachment.personId))
                                attachment?.assetId != null ->
                                    navigator.navigate(AssetsRoute(attachment.assetId))
                                attachment?.projectId != null ->
                                    navigator.navigate(ProjectsRoute(attachment.projectId))
                                else -> navigator.navigate(StorageRoute)
                            }
                        }
                        GlobalSearchHitType.COMMAND -> commands[hit.subtitle]?.second
                            ?.let(navigator::navigate)
                    }
                },
            )
        }
        entry<SettingsRoute> {
            SettingsScreen(
                preferences = uiState.preferences,
                settingsUi = settingsUi,
                categories = catalog.categories,
                onBack = dropUnlessResumed { navigator.goBack() },
                onOpenBackup = homeNavigation.onOpenBackup,
                onOpenPlace = { key -> navigator.navigate(PlacesRoute(key)) },
                onAction = onSettingsAction,
            )
        }
        entry<TrashRoute> {
            val trashViewModel: TrashViewModel = hiltViewModel()
            val trashedTasks by trashViewModel.trashedTasks.collectAsStateWithLifecycle()
            TrashScreen(
                tasks = trashedTasks,
                onBack = dropUnlessResumed { navigator.goBack() },
                onRestore = trashViewModel::restore,
                onPurge = trashViewModel::purge,
            )
        }
        entry<TemplatesRoute> {
            val templatesViewModel: TemplatesViewModel = hiltViewModel()
            val templates by templatesViewModel.templates.collectAsStateWithLifecycle()
            TemplatesScreen(
                templates = templates,
                onBack = dropUnlessResumed { navigator.goBack() },
                onEdit = templatesViewModel::edit,
                onDuplicate = templatesViewModel::duplicate,
                onMoveUp = templatesViewModel::moveUp,
                onMoveDown = templatesViewModel::moveDown,
                onDelete = templatesViewModel::delete,
            )
        }
        entry<StorageRoute> {
            val storageViewModel: StorageViewModel = hiltViewModel()
            val storageState by storageViewModel.uiState.collectAsStateWithLifecycle()
            StorageScreen(
                state = storageState,
                onAction = storageViewModel::onAction,
                onBack = dropUnlessResumed { navigator.goBack() },
            )
        }
        entry<BackupRoute> {
            val deviceCheckViewModel: DeviceCheckViewModel = hiltViewModel()
            val deviceCheck by deviceCheckViewModel.uiState.collectAsStateWithLifecycle()
            BackupScreen(
                onBack = dropUnlessResumed {
                    onBackupAction(BackupUserAction.CancelBackupRestore)
                    onSettingsAction(SettingsUserAction.CancelSyncPullPreview)
                    navigator.goBack()
                },
                onExport = { onBackupAction(BackupUserAction.ExportBackup(it)) },
                onExportEncrypted = { uri, passphrase ->
                    onBackupAction(BackupUserAction.ExportEncryptedBackup(uri, passphrase))
                },
                onExportIcs = { onBackupAction(BackupUserAction.ExportIcsBackup(it)) },
                onImportIcs = { onBackupAction(BackupUserAction.ImportIcsBackup(it)) },
                onConfirmIcsImport = { onBackupAction(BackupUserAction.ConfirmIcsImport) },
                onImport = { uri, passphrase ->
                    onBackupAction(BackupUserAction.PrepareBackupRestore(uri, passphrase))
                },
                importState = backupImport,
                versionedBackup = versionedBackup,
                onVersionedBackupAction = onBackupAction,
                onConfirmRestore = { onBackupAction(BackupUserAction.ConfirmBackupRestore) },
                onCancelRestore = { onBackupAction(BackupUserAction.CancelBackupRestore) },
                lastBackupAtEpochMillis = uiState.preferences.lastBackupAtEpochMillis,
                lastSyncAtEpochMillis = uiState.preferences.lastG1SyncAtEpochMillis,
                lastSyncErrorAtEpochMillis = uiState.preferences.lastSyncErrorAtEpochMillis,
                onOpenStorage = dropUnlessResumed { navigator.navigate(StorageRoute) },
                deviceCheckContent = {
                    DeviceCheckSection(
                        state = deviceCheck,
                        onOpen = deviceCheckViewModel::open,
                        onRefresh = deviceCheckViewModel::refresh,
                        onClose = deviceCheckViewModel::close,
                        onVersionedFolderPicked = {
                            onBackupAction(BackupUserAction.SetVersionedBackupFolder(it))
                        },
                        onSyncFolderPicked = {
                            onSettingsAction(SettingsUserAction.SetSyncFolderUri(it.toString()))
                        },
                        onOpenAppSettings = dropUnlessResumed { navigator.navigate(SettingsRoute) },
                    )
                },
                syncContent = {
                    DataSyncSection(
                        preferences = uiState.preferences,
                        hasWebDavPassword = settingsUi.hasWebDavPassword,
                        syncConflictPreview = settingsUi.syncConflictPreview,
                        syncConnection = settingsUi.syncConnection,
                        syncConnectionChecking = settingsUi.syncConnectionChecking,
                        onAction = onSettingsAction,
                    )
                },
            )
        }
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
        entry<FinanceRoute> {
            FinanceBoardScreen(
                board = financeBoard,
                pendingReceiptDraft = pendingReceiptDraft,
                onBack = dropUnlessResumed { navigator.goBack() },
                onOpenTask = { task ->
                    onAction(TaskUserAction.ShowEditTaskDialog(task))
                },
                onCreateBillReminder = { title ->
                    onCatalogAction(CatalogUserAction.CreateBillReminder(title))
                },
                onAddExpense = { amountMinor, merchant, note ->
                    onFinanceAction(
                        FinanceUserAction.AddExpenseLog(
                            amountMinor = amountMinor,
                            merchant = merchant,
                            note = note,
                        ),
                    )
                },
                onScanReceipt = { uri ->
                    onFinanceAction(FinanceUserAction.ScanReceiptImage(uri))
                },
                onConfirmReceipt = { draft ->
                    onFinanceAction(FinanceUserAction.ConfirmReceiptExpense(draft))
                },
                onDismissReceipt = {
                    onFinanceAction(FinanceUserAction.DismissReceiptDraft)
                },
                onUpdateReceiptDraft = { draft ->
                    onFinanceAction(FinanceUserAction.UpdateReceiptDraft(draft))
                },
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
                initialDate = uiState.selectedDate,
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
        entry<FocusRoute> { key ->
            val focusTask = remember(
                key.taskId,
                uiState.activeTasks,
                uiState.tasksForSelectedDate,
                uiState.upcomingTasks,
                uiState.overdueTasks,
            ) {
                uiState.activeTasks.find { it.id == key.taskId }
                    ?: uiState.tasksForSelectedDate.find { it.id == key.taskId }
                    ?: uiState.upcomingTasks.find { it.id == key.taskId }
                    ?: uiState.overdueTasks.find { it.id == key.taskId }
            }
            FocusScreen(
                task = focusTask,
                session = focusState.session?.takeIf { it.taskId == key.taskId },
                ready = focusState.ready,
                onStart = onFocusStart,
                onPause = onFocusPause,
                onResume = onFocusResume,
                onStop = onFocusStop,
                onAdvancePhase = onFocusAdvancePhase,
                onSkipBreak = onFocusSkipBreak,
                onLogMinutes = { taskId, minutes ->
                    onAction(TaskUserAction.LogFocusMinutes(taskId, minutes))
                },
                preferences = uiState.preferences,
                onBack = dropUnlessResumed { navigator.goBack() },
                onComplete = { taskId, elapsedMinutes ->
                    if (elapsedMinutes > 0) {
                        onAction(TaskUserAction.LogFocusMinutes(taskId, elapsedMinutes))
                    }
                    onFocusStop(taskId)
                    onAction(TaskUserAction.UpdateTaskCompletion(taskId, isCompleted = true))
                    navigator.goBack()
                },
            )
        }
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
