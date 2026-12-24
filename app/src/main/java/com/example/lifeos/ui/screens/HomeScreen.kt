package com.example.lifeos.ui.screens

import androidx.activity.compose.ReportDrawn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.example.lifeos.domain.AssistantSuggestionRules
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.catalog.CatalogUserAction
import com.example.lifeos.ui.components.QuickAddBar
import com.example.lifeos.ui.components.SelectionActionBar
import com.example.lifeos.ui.components.TodaySectionOrderControl
import com.example.lifeos.ui.components.TodayStarterCard
import com.example.lifeos.ui.journal.JournalUserAction
import com.example.lifeos.ui.navigation.HomeScreenNavigation
import com.example.lifeos.ui.settings.SettingsUserAction
import java.time.LocalTime

@Composable
fun HomeScreen(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    homeTab: HomeTab,
    onAction: (TaskUserAction) -> Unit,
    onSettingsAction: (SettingsUserAction) -> Unit,
    onCatalogAction: (CatalogUserAction) -> Unit,
    onJournalAction: (JournalUserAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    navigation: HomeScreenNavigation,
    modifier: Modifier = Modifier,
    onOpenNotebooks: (() -> Unit)? = null,
) {
    val dialogs = rememberHomeDialogState()
    val evening = rememberEveningPreparationState(uiState.activeTasks)
    var filtersExpanded by rememberSaveable { mutableStateOf(value = false) }
    var showStarterExamples by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf {
            (listState.firstVisibleItemIndex == 0) &&
                (listState.firstVisibleItemScrollOffset < 48)
        }
    }
    val emptyToday = homeTab == HomeTab.TODAY &&
        uiState.activeTasks.isEmpty() &&
        uiState.todayHub.todayJournal == null &&
        !uiState.filters.archivedOnly
    val showStarter = homeTab == HomeTab.TODAY &&
        (emptyToday || !uiState.preferences.onboardingCompleted || showStarterExamples)

    ReportDrawn()

    HomeDialogs(
        uiState = uiState,
        catalog = catalog,
        homeTab = homeTab,
        dialogs = dialogs,
        evening = evening,
        snackbarHostState = snackbarHostState,
        onAction = onAction,
        onSettingsAction = onSettingsAction,
        onJournalAction = onJournalAction,
        onOpenEditTask = navigation.onOpenEditTask,
    )

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (uiState.selectionMode) {
                HomeSelectionBar(uiState, catalog, onAction)
            }
        },
        topBar = { HomeTopBar(homeTab, navigation, onAction) },
        floatingActionButton = {
            if (!uiState.selectionMode) {
                HomeCreateFab(fabExpanded, navigation, onJournalAction)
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
                HomeSearchAndFilters(
                    uiState = uiState,
                    catalog = catalog,
                    filtersExpanded = filtersExpanded,
                    onToggleFilters = { filtersExpanded = !filtersExpanded },
                    onAction = onAction,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            if (!uiState.selectionMode) {
                item { HomeQuickAdd(uiState, onAction) }
            }

            if (showStarter && !uiState.selectionMode) {
                item(key = "today_starter") {
                    TodayStarterCard(
                        showExamples = showStarterExamples,
                        onAddTask = {
                            navigation.onOpenAddKind(LifeItemKind.TASK)
                            onSettingsAction(SettingsUserAction.SetOnboardingCompleted(true))
                        },
                        onShowExamples = { showStarterExamples = true },
                        onRemoveExamples = {
                            showStarterExamples = false
                            onSettingsAction(SettingsUserAction.SetOnboardingCompleted(true))
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            if (homeTab == HomeTab.TODAY && !uiState.selectionMode) {
                item(key = "today_section_order") {
                    TodaySectionOrderControl(
                        order = uiState.preferences.todaySectionOrder,
                        onSave = { sections, onSaved ->
                            onSettingsAction(SettingsUserAction.SetTodaySectionOrder(sections, onSaved))
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            item {
                when (homeTab) {
                    HomeTab.TODAY -> HomeTodayContent(
                        uiState = uiState,
                        catalog = catalog,
                        dialogs = dialogs,
                        evening = evening,
                        navigation = navigation,
                        onAction = onAction,
                        onSettingsAction = onSettingsAction,
                        onCatalogAction = onCatalogAction,
                        onJournalAction = onJournalAction,
                        onOpenNotebooks = onOpenNotebooks,
                    )

                    HomeTab.AREAS -> HomeAreasContent(uiState, catalog, navigation, onAction)

                    HomeTab.CALENDAR -> HomeCalendarContent(uiState, catalog, navigation, onAction)

                    HomeTab.MORE -> Unit
                }
            }

            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}

@Composable
private fun HomeSelectionBar(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    onAction: (TaskUserAction) -> Unit,
) {
    SelectionActionBar(
        selectedCount = uiState.selectedTaskIds.size,
        showArchivedOnly = uiState.filters.archivedOnly,
        categories = catalog.categories,
        projects = catalog.projects.filterNot { it.isArchived },
        onSelectAll = { onAction(TaskUserAction.SelectAllVisibleTasks) },
        onClearSelection = { onAction(TaskUserAction.ClearTaskSelection) },
        onCompleteSelected = { onAction(TaskUserAction.CompleteSelectedTasks) },
        onMoveSelectedToToday = {
            onAction(TaskUserAction.RescheduleSelectedToToday)
        },
        onMoveSelectedToTomorrow = {
            onAction(TaskUserAction.RescheduleSelectedToTomorrow)
        },
        onMoveSelectedToThisEvening = {
            onAction(TaskUserAction.RescheduleSelectedToThisEvening)
        },
        onMoveSelectedToDate = { date ->
            onAction(TaskUserAction.MoveSelectedToDate(date))
        },
        onMoveSelectedToCategory = { categoryId ->
            onAction(TaskUserAction.MoveSelectedToCategory(categoryId))
        },
        onMoveSelectedToProject = { projectId ->
            onAction(TaskUserAction.MoveSelectedToProject(projectId))
        },
        onArchiveSelected = { onAction(TaskUserAction.ArchiveSelectedTasks) },
        onUnarchiveSelected = { onAction(TaskUserAction.UnarchiveSelectedTasks) },
        onDeleteSelected = { onAction(TaskUserAction.DeleteSelectedTasks) },
        onExit = { onAction(TaskUserAction.ExitSelectionMode) },
    )
}

@Composable
private fun HomeQuickAdd(uiState: TaskUiState, onAction: (TaskUserAction) -> Unit) {
    val suggestions = remember(uiState.templates) {
        AssistantSuggestionRules.suggest(
            now = LocalTime.now(),
            templates = uiState.templates,
        )
    }
    QuickAddBar(
        onExpand = { onAction(TaskUserAction.ExpandQuickAdd(it)) },
        onQuickAdd = { title, date, time, ignoredCueKinds ->
            onAction(
                TaskUserAction.QuickAddTask(
                    title = title,
                    date = date,
                    notificationTime = time,
                    ignoredCueKinds = ignoredCueKinds,
                ),
            )
        },
        onMultilineAdd = { lines, mode, date, time ->
            onAction(
                TaskUserAction.ConfirmMultilineAdd(
                    lines = lines,
                    mode = mode,
                    date = date,
                    notificationTime = time,
                ),
            )
        },
        selectedDate = uiState.selectedDate,
        suggestions = suggestions,
        showExamples = true,
        onApplyRoutine = { slot ->
            onAction(TaskUserAction.ApplyRoutine(slot))
        },
        onApplyTemplate = { templateId ->
            onAction(TaskUserAction.ApplyAssistantTemplate(templateId))
        },
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}
