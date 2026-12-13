package com.example.lifeos.ui.screens

import androidx.activity.compose.ReportDrawn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.R
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.TaskViewModel
import com.example.lifeos.ui.backup.BackupViewModel
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.catalog.CatalogUserAction
import com.example.lifeos.ui.catalog.CatalogViewModel
import com.example.lifeos.ui.finance.FinanceViewModel
import com.example.lifeos.ui.journal.JournalUserAction
import com.example.lifeos.ui.journal.JournalViewModel
import com.example.lifeos.ui.settings.SettingsViewModel
import com.example.lifeos.domain.GlobalSearchHitType
import com.example.lifeos.ui.components.ArchiveFilterRow
import com.example.lifeos.ui.components.CategoryFilterRow
import com.example.lifeos.ui.components.GtdFilterRow
import com.example.lifeos.ui.components.LifeAreasSection
import com.example.lifeos.ui.components.LifeReviewDialog
import com.example.lifeos.ui.components.ProjectFilterRow
import com.example.lifeos.domain.AssistantSuggestionRules
import com.example.lifeos.ui.components.QuickAddBar
import com.example.lifeos.ui.components.StarredFilterRow
import com.example.lifeos.ui.components.SelectionActionBar
import com.example.lifeos.ui.components.SortOrderRow
import com.example.lifeos.ui.components.TodayHubSection
import com.example.lifeos.ui.navigation.HomeScreenNavigation
import com.example.lifeos.ui.navigation.ReminderNavHost
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Screen-level route: ViewModel burada kalır (Google: VM’i alt composable’a geçirme).
 */
@Composable
fun MainScreen(
    viewModel: TaskViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    backupViewModel: BackupViewModel = hiltViewModel(),
    catalogViewModel: CatalogViewModel = hiltViewModel(),
    financeViewModel: FinanceViewModel = hiltViewModel(),
    journalViewModel: JournalViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val catalog by catalogViewModel.uiState.collectAsStateWithLifecycle()
    val settingsMessage by settingsViewModel.userMessage.collectAsStateWithLifecycle()
    val settingsUi by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val pendingEncryptedImportUri by backupViewModel.pendingEncryptedImportUri
        .collectAsStateWithLifecycle()
    val financeBoard by financeViewModel.board.collectAsStateWithLifecycle()
    val pendingReceiptDraft by financeViewModel.pendingReceiptDraft.collectAsStateWithLifecycle()
    val showJournalEditor by journalViewModel.showEditor.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    ReminderNavHost(
        uiState = uiState,
        editorState = editorState,
        catalog = catalog,
        onAction = viewModel::onAction,
        onSettingsAction = settingsViewModel::onAction,
        onBackupAction = backupViewModel::onAction,
        pendingEncryptedImportUri = pendingEncryptedImportUri,
        onCatalogAction = catalogViewModel::onAction,
        onFinanceAction = financeViewModel::onAction,
        financeBoard = financeBoard,
        pendingReceiptDraft = pendingReceiptDraft,
        onJournalAction = journalViewModel::onAction,
        showJournalEditor = showJournalEditor,
        settingsMessage = settingsMessage,
        settingsUi = settingsUi,
        onSettingsMessageShown = settingsViewModel::onMessageShown,
        snackbarHostState = snackbarHostState,
    )
}

@Composable
fun HomeScreen(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    homeTab: HomeTab,
    onAction: (TaskUserAction) -> Unit,
    onCatalogAction: (CatalogUserAction) -> Unit,
    onJournalAction: (JournalUserAction) -> Unit,
    showJournalEditor: Boolean,
    snackbarHostState: SnackbarHostState,
    navigation: HomeScreenNavigation,
    modifier: Modifier = Modifier,
) {
    var showDropdownMenu by remember { mutableStateOf(value = false) }
    var showCreateMenu by remember { mutableStateOf(value = false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(value = false) }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf {
            (listState.firstVisibleItemIndex == 0) &&
                (listState.firstVisibleItemScrollOffset < 48)
        }
    }
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val useTwoPaneCalendar = adaptiveInfo.windowSizeClass
        .isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)

    ReportDrawn()

    val activeFilterCount =
        uiState.selectedCategoryFilter.size +
            (if (uiState.selectedProjectFilter != null) 1 else 0) +
            (if (uiState.gtdStatusFilter != null) 1 else 0) +
            (if (uiState.showStarredOnly) 1 else 0) +
            (if (uiState.showArchivedOnly) 1 else 0) +
            (if (uiState.hideCompleted) 1 else 0)
    val todayLabel = remember {
        LocalDate.now()
            .format(DateTimeFormatter.ofPattern("d MMM · EEE", Locale.forLanguageTag("tr")))
            .replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("tr")) else it.toString()
            }
    }

    UserMessageEffect(
        userMessage = uiState.userMessage,
        snackbarHostState = snackbarHostState,
        onMessageShown = { onAction(TaskUserAction.UserMessageShown) },
        onUndoDelete = { onAction(TaskUserAction.UndoDelete) },
    ) {
        onAction(TaskUserAction.DiscardUndoDelete)
    }

    uiState.pendingBlockedCompletion?.let { [task, blocker] ->
        AlertDialog(
            onDismissRequest = { onAction(TaskUserAction.CancelBlockedCompletion) },
            title = { Text(stringResource(R.string.blocked_completion_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.blocked_completion_body,
                        task.title,
                        blocker.title,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { onAction(TaskUserAction.ConfirmBlockedCompletion) }) {
                    Text(stringResource(R.string.blocked_completion_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(TaskUserAction.CancelBlockedCompletion) }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showJournalEditor) {
        var journalBody by remember(uiState.todayHub.todayJournal?.id) {
            mutableStateOf(uiState.todayHub.todayJournal?.body.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { onJournalAction(JournalUserAction.Hide) },
            title = { Text(stringResource(R.string.journal_editor_title)) },
            text = {
                OutlinedTextField(
                    value = journalBody,
                    onValueChange = { journalBody = it },
                    label = { Text(stringResource(R.string.journal_body_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onJournalAction(
                            JournalUserAction.Upsert(
                                body = journalBody,
                                entryDate = LocalDate.now(),
                                id = uiState.todayHub.todayJournal?.id ?: 0L,
                            ),
                        )
                    },
                    enabled = journalBody.isNotBlank(),
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { onJournalAction(JournalUserAction.Hide) }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (uiState.showLifeReview) {
        uiState.lifeReview?.let { review ->
            LifeReviewDialog(
                review = review,
            ) { onAction(TaskUserAction.CloseLifeReview) }
        }
    }

    if (uiState.showCommandPalette) {
        val searchHits = catalog.searchHits(uiState.searchQuery, uiState.activeTasks)
        AlertDialog(
            onDismissRequest = { onAction(TaskUserAction.CloseCommandPalette) },
            title = { Text(stringResource(R.string.command_palette_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { onAction(TaskUserAction.SearchQueryChanged(it)) },
                        placeholder = { Text(stringResource(R.string.global_search_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (searchHits.isEmpty() && uiState.searchQuery.isNotBlank()) {
                        Text(stringResource(R.string.global_search_empty))
                    }
                    searchHits.take(12).forEach { [type, id, title, subtitle] ->
                        Text(
                            text = buildString {
                                append(title)
                                subtitle?.let {
                                    append(" · ")
                                    append(it)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAction(TaskUserAction.CloseCommandPalette)
                                    when (type) {
                                        GlobalSearchHitType.TASK -> {
                                            uiState.activeTasks.find { it.id == id }
                                                ?.let(navigation.onOpenEditTask)
                                        }
                                        GlobalSearchHitType.PERSON -> navigation.onOpenPeople()
                                        GlobalSearchHitType.ASSET -> navigation.onOpenAssets()
                                        GlobalSearchHitType.PROJECT -> navigation.onOpenProjects()
                                        GlobalSearchHitType.GOAL -> navigation.onOpenGoals()
                                        GlobalSearchHitType.CATEGORY ->
                                            onAction(TaskUserAction.ToggleCategoryFilter(id))
                                        GlobalSearchHitType.COMMAND -> Unit
                                    }
                                }
                                .padding(vertical = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onAction(TaskUserAction.CloseCommandPalette) }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (uiState.selectionMode) {
                SelectionActionBar(
                    selectedCount = uiState.selectedTaskIds.size,
                    showArchivedOnly = uiState.showArchivedOnly,
                    onSelectAll = { onAction(TaskUserAction.SelectAllVisibleTasks) },
                    onClearSelection = { onAction(TaskUserAction.ClearTaskSelection) },
                    onCompleteSelected = { onAction(TaskUserAction.CompleteSelectedTasks) },
                    onArchiveSelected = { onAction(TaskUserAction.ArchiveSelectedTasks) },
                    onUnarchiveSelected = { onAction(TaskUserAction.UnarchiveSelectedTasks) },
                    onDeleteSelected = { onAction(TaskUserAction.DeleteSelectedTasks) },
                    onExit = { onAction(TaskUserAction.ExitSelectionMode) },
                )
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.home_greeting),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showDropdownMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.menu),
                        )
                    }
                    DropdownMenu(
                        expanded = showDropdownMenu,
                        onDismissRequest = { showDropdownMenu = false },
                        shape = MaterialTheme.shapes.large,
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.selection_mode_cd)) },
                            onClick = {
                                showDropdownMenu = false
                                onAction(TaskUserAction.EnterSelectionMode())
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.command_palette_menu)) },
                            onClick = {
                                showDropdownMenu = false
                                onAction(TaskUserAction.OpenCommandPalette)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.life_review_menu)) },
                            onClick = {
                                showDropdownMenu = false
                                onAction(TaskUserAction.OpenLifeReview)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.settings_menu)) },
                            onClick = {
                                showDropdownMenu = false
                                navigation.onOpenSettings()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.backup_menu)) },
                            onClick = {
                                showDropdownMenu = false
                                navigation.onOpenBackup()
                            },
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        },
        floatingActionButton = {
            if (!uiState.selectionMode) {
                Column(horizontalAlignment = Alignment.End) {
                    DropdownMenu(
                        expanded = showCreateMenu,
                        onDismissRequest = { showCreateMenu = false },
                        shape = MaterialTheme.shapes.large,
                    ) {
                        CreateKindMenuItem(
                            labelRes = R.string.kind_task,
                            kind = LifeItemKind.TASK,
                        ) {
                            showCreateMenu = false
                            navigation.onOpenAddKind(it)
                        }
                        CreateKindMenuItem(
                            labelRes = R.string.kind_habit,
                            kind = LifeItemKind.HABIT,
                        ) {
                            showCreateMenu = false
                            navigation.onOpenAddKind(it)
                        }
                        CreateKindMenuItem(
                            labelRes = R.string.kind_event,
                            kind = LifeItemKind.EVENT,
                        ) {
                            showCreateMenu = false
                            navigation.onOpenAddKind(it)
                        }
                        CreateKindMenuItem(
                            labelRes = R.string.kind_reminder,
                            kind = LifeItemKind.REMINDER,
                        ) {
                            showCreateMenu = false
                            navigation.onOpenAddKind(it)
                        }
                        CreateKindMenuItem(
                            labelRes = R.string.kind_note,
                            kind = LifeItemKind.NOTE,
                        ) {
                            showCreateMenu = false
                            navigation.onOpenAddKind(it)
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.create_person)) },
                            onClick = {
                                showCreateMenu = false
                                navigation.onOpenPeople()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.create_asset)) },
                            onClick = {
                                showCreateMenu = false
                                navigation.onOpenAssets()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.create_project)) },
                            onClick = {
                                showCreateMenu = false
                                navigation.onOpenProjects()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.create_goal)) },
                            onClick = {
                                showCreateMenu = false
                                navigation.onOpenGoals()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.create_journal)) },
                            onClick = {
                                showCreateMenu = false
                                onJournalAction(JournalUserAction.Show)
                            },
                        )
                    }
                    ExtendedFloatingActionButton(
                        onClick = { showCreateMenu = true },
                        expanded = fabExpanded,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = MaterialTheme.shapes.large,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.create_menu_cd),
                            )
                        },
                        text = { Text(stringResource(R.string.add_task_cd)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) {
                    focusManager.clearFocus()
                },
            contentPadding = innerPadding,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                SearchAndFilterSection(
                    searchQuery = uiState.searchQuery,
                    onSearchQueryChanged = { onAction(TaskUserAction.SearchQueryChanged(it)) },
                    filtersExpanded = filtersExpanded,
                    activeFilterCount = activeFilterCount,
                    onToggleFilters = { filtersExpanded = !filtersExpanded },
                    modifier = Modifier.padding(horizontal = 20.dp),
                ) {
                    CategoryFilterRow(
                        categories = catalog.categories,
                        selectedCategories = uiState.selectedCategoryFilter,
                        onCategoryToggled = {
                            onAction(TaskUserAction.ToggleCategoryFilter(it))
                        },
                        onClearFilter = { onAction(TaskUserAction.ClearCategoryFilter) },
                    ) {
                        onAction(TaskUserAction.ClearCategoryFilter)
                    }
                    GtdFilterRow(
                        selected = uiState.gtdStatusFilter,
                        onSelected = { onAction(TaskUserAction.SetGtdStatusFilter(it)) },
                    )
                    ProjectFilterRow(
                        projects = catalog.projects,
                        selectedProjectId = uiState.selectedProjectFilter,
                        onSelected = { onAction(TaskUserAction.SetProjectFilter(it)) },
                    )
                    StarredFilterRow(
                        showStarredOnly = uiState.showStarredOnly,
                        onToggle = { onAction(TaskUserAction.ToggleStarredFilter) },
                    )
                    ArchiveFilterRow(
                        showArchivedOnly = uiState.showArchivedOnly,
                        onToggle = { onAction(TaskUserAction.ToggleArchivedFilter) },
                    )
                    SortOrderRow(
                        selected = uiState.sortOrder,
                        onSortSelected = { onAction(TaskUserAction.SetSortOrder(it)) },
                        hideCompleted = uiState.hideCompleted,
                    ) {
                        onAction(TaskUserAction.ToggleHideCompleted)
                    }
                }
            }

            if (!uiState.selectionMode) {
                item {
                    val suggestions = remember(uiState.templates) {
                        AssistantSuggestionRules.suggest(
                            now = LocalTime.now(),
                            templates = uiState.templates,
                        )
                    }
                    QuickAddBar(
                        onQuickAdd = { title, date, time ->
                            onAction(
                                TaskUserAction.QuickAddTask(
                                    title = title,
                                    date = date,
                                    notificationTime = time,
                                ),
                            )
                        },
                        selectedDate = uiState.selectedDate,
                        suggestions = suggestions,
                        onApplyRoutine = { slot ->
                            onAction(TaskUserAction.ApplyRoutine(slot))
                        },
                        onApplyTemplate = { templateId ->
                            onAction(TaskUserAction.ApplyAssistantTemplate(templateId))
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            item {
                when (homeTab) {
                    HomeTab.TODAY -> {
                        val insight = uiState.weeklyInsight
                        val resources = LocalResources.current
                        TodayHubSection(
                            hub = uiState.todayHub,
                            categories = catalog.categories,
                            onToggleHabit = {
                                onAction(TaskUserAction.ToggleHabitCompletion(it))
                            },
                            onTaskCompleted = { id, completed ->
                                onAction(TaskUserAction.UpdateTaskCompletion(id, completed))
                            },
                            onTaskClick = navigation.onOpenEditTask,
                            onPromoteNote = { noteId ->
                                onAction(TaskUserAction.PromoteNoteToTask(noteId))
                            },
                            onApplyRoutine = { slot ->
                                onAction(TaskUserAction.ApplyRoutine(slot))
                            },
                            onAddKind = { kind ->
                                onAction(TaskUserAction.ShowTaskEditorForKind(kind))
                            },
                            onMarkPersonContacted = { personId ->
                                onCatalogAction(CatalogUserAction.MarkPersonContacted(personId))
                            },
                            onOpenPeople = navigation.onOpenPeople,
                            onOpenAssets = navigation.onOpenAssets,
                            onCreateMaintenanceReminder = { assetId ->
                                onCatalogAction(
                                    CatalogUserAction.CreateMaintenanceReminder(assetId),
                                )
                            },
                            onOpenJournal = {
                                onJournalAction(JournalUserAction.Show)
                            },
                            weeklyInsightTitle = stringResource(R.string.weekly_insight_title),
                            weeklyInsightBody = stringResource(
                                R.string.weekly_insight_body,
                                insight.completedCount,
                                insight.openCount,
                                insight.overdueCount,
                                insight.habitStreakDays,
                            ),
                            rescheduleLines = insight.topRescheduled.map { item ->
                                resources.getString(
                                    R.string.reschedule_insight_item,
                                    item.title,
                                    item.rescheduleCount,
                                )
                            },
                            healthHabitContext = uiState.healthHabitContext,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                        )
                    }

                    HomeTab.AREAS -> {
                        LifeAreasSection(
                            categories = catalog.categories,
                            tasks = uiState.activeTasks,
                            projects = catalog.projects,
                            goals = catalog.goals,
                            habitCompletions = catalog.habitCompletions,
                            selectedAreaIds = uiState.selectedCategoryFilter,
                            onAreaClick = {
                                onAction(TaskUserAction.ToggleCategoryFilter(it))
                            },
                            onClearFilter = {
                                onAction(TaskUserAction.ClearCategoryFilter)
                            },
                            onManageAreas = navigation.onOpenCategories,
                            onTaskClick = navigation.onOpenEditTask,
                            onOpenGoals = navigation.onOpenGoals,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                        )
                    }

                    HomeTab.CALENDAR -> {
                        PlanTabContent(
                            uiState = uiState,
                            catalog = catalog,
                            onAction = onAction,
                            onOpenEditTask = navigation.onOpenEditTask,
                            onOpenFocus = navigation.onOpenFocus,
                            useTwoPaneCalendar = useTwoPaneCalendar,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    HomeTab.MORE -> Unit
                }
            }

            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}
