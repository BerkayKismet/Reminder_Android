package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import com.example.lifeos.R
import com.example.lifeos.domain.BackupFreshness
import com.example.lifeos.domain.EveningWindDownRules
import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.catalog.CatalogUserAction
import com.example.lifeos.ui.components.ArchiveFilterRow
import com.example.lifeos.ui.components.CategoryFilterRow
import com.example.lifeos.ui.components.DurationFilterRow
import com.example.lifeos.ui.components.GtdFilterRow
import com.example.lifeos.ui.components.LifeAreasSection
import com.example.lifeos.ui.components.MergeTagsDialog
import com.example.lifeos.ui.components.PlaceFilterRow
import com.example.lifeos.ui.components.ProjectFilterRow
import com.example.lifeos.ui.components.SaveSavedViewDialog
import com.example.lifeos.ui.components.SavedViewsRow
import com.example.lifeos.ui.components.SortOrderRow
import com.example.lifeos.ui.components.StarredFilterRow
import com.example.lifeos.ui.components.TagFilterRow
import com.example.lifeos.ui.components.TodayHubSection
import com.example.lifeos.ui.journal.JournalUserAction
import com.example.lifeos.ui.navigation.HomeScreenNavigation
import com.example.lifeos.ui.settings.SettingsUserAction
import java.time.LocalDate

@Composable
internal fun HomeSearchAndFilters(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    filtersExpanded: Boolean,
    onAction: (TaskUserAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filters = uiState.filters
    SearchAndFilterSection(
        searchQuery = uiState.searchQuery,
        onSearchQueryChanged = { onAction(TaskUserAction.SearchQueryChanged(it)) },
        filtersExpanded = filtersExpanded,
        activeFilterCount = filters.activeCount,
        showClearNarrowingFilters = uiState.searchQuery.isNotBlank() &&
            uiState.hasNarrowingFilters &&
            uiState.filteredTasks.isEmpty() &&
            uiState.filteredUpcomingTasks.isEmpty() &&
            uiState.filteredOverdueTasks.isEmpty(),
        onClearNarrowingFilters = {
            onAction(TaskUserAction.ClearNarrowingFilters)
        },
        modifier = modifier,
    ) {
        var showMergeTags by remember { mutableStateOf(false) }
        var showSaveView by remember { mutableStateOf(false) }
        SavedViewsRow(
            views = uiState.savedViews,
            activeViewId = uiState.activeSavedViewId,
            canSaveCurrent = filters.isActive,
            onSaveClick = { showSaveView = true },
            onApply = { onAction(TaskUserAction.ApplySavedView(it)) },
            onDelete = { onAction(TaskUserAction.DeleteSavedView(it)) },
        )
        if (showSaveView) {
            SaveSavedViewDialog(
                onDismiss = { showSaveView = false },
                onConfirm = { name ->
                    showSaveView = false
                    onAction(TaskUserAction.SaveCurrentView(name))
                },
            )
        }
        CategoryFilterRow(
            categories = catalog.categories,
            selectedCategories = filters.categoryIds,
            onCategoryToggled = {
                onAction(TaskUserAction.ToggleCategoryFilter(it))
            },
            onClearFilter = { onAction(TaskUserAction.ClearCategoryFilter) },
        ) {
            onAction(TaskUserAction.ClearCategoryFilter)
        }
        TagFilterRow(
            availableTags = uiState.availableTags,
            selectedTags = filters.tags,
            onTagToggled = { onAction(TaskUserAction.ToggleTagFilter(it)) },
            onClearFilter = { onAction(TaskUserAction.ClearTagFilter) },
            onMergeClick = { showMergeTags = true },
        )
        if (showMergeTags) {
            MergeTagsDialog(
                availableTags = uiState.availableTags,
                onDismiss = { showMergeTags = false },
                onConfirm = { from, into ->
                    showMergeTags = false
                    onAction(TaskUserAction.MergeTags(from, into))
                },
            )
        }
        ProjectFilterRow(
            projects = catalog.projects,
            selectedProjectId = filters.projectId,
            onSelected = { onAction(TaskUserAction.SetProjectFilter(it)) },
        )
        SortOrderRow(
            selected = uiState.sortOrder,
            onSortSelected = { onAction(TaskUserAction.SetSortOrder(it)) },
            hideCompleted = filters.hideCompleted,
        ) {
            onAction(TaskUserAction.ToggleHideCompleted)
        }
        var showMore by rememberSaveable { mutableStateOf(false) }
        // Etkin bir filtre kapalı bölümde gizli kalmasın.
        val moreActive = filters.placeKey != null ||
            filters.maxEstimatedMinutes != null ||
            filters.gtdStatus != null ||
            filters.starredOnly ||
            filters.archivedOnly
        if (!moreActive) {
            TextButton(onClick = { showMore = !showMore }) {
                Text(stringResource(if (showMore) R.string.filters_less else R.string.filters_more))
            }
        }
        if (showMore || moreActive) {
            PlaceFilterRow(
                places = catalog.places.filterNot { it.isArchived },
                selectedPlaceKey = filters.placeKey,
                onPlaceSelected = {
                    onAction(TaskUserAction.SetPlaceKeyFilter(it))
                },
            )
            DurationFilterRow(
                selectedMaxMinutes = filters.maxEstimatedMinutes,
                onSelected = {
                    onAction(TaskUserAction.SetMaxEstimatedMinutesFilter(it))
                },
            )
            GtdFilterRow(
                selected = filters.gtdStatus,
                onSelected = { onAction(TaskUserAction.SetGtdStatusFilter(it)) },
            )
            StarredFilterRow(
                showStarredOnly = filters.starredOnly,
                onToggle = { onAction(TaskUserAction.ToggleStarredFilter) },
            )
            ArchiveFilterRow(
                showArchivedOnly = filters.archivedOnly,
                onToggle = { onAction(TaskUserAction.ToggleArchivedFilter) },
            )
        }
    }
}

@Composable
internal fun HomeTodayContent(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    dialogs: HomeDialogState,
    evening: EveningPreparationState,
    navigation: HomeScreenNavigation,
    onAction: (TaskUserAction) -> Unit,
    onSettingsAction: (SettingsUserAction) -> Unit,
    onCatalogAction: (CatalogUserAction) -> Unit,
    onJournalAction: (JournalUserAction) -> Unit,
    onOpenNotebooks: (() -> Unit)?,
) {
    val insight = uiState.weeklyInsight
    val resources = LocalResources.current
    val hasUndatedInbox = remember(uiState.todayHub.undatedInbox) {
        UndatedInboxRules.processingQueue(uiState.todayHub.undatedInbox).isNotEmpty()
    }
    TodayHubSection(
        hub = uiState.todayHub,
        sectionOrder = uiState.preferences.todaySectionOrder,
        planningContent = {
            if (!uiState.selectionMode) {
                TodayTaskPlanningSuggestion(
                    tasks = uiState.activeTasks,
                    workAvailability = uiState.preferences.workAvailability,
                    onAction = onAction,
                )
            }
        },
        onProcessUndatedInbox = if (!hasUndatedInbox) null else {
            {
                onAction(TaskUserAction.ResetInboxWrite)
                dialogs.showInboxProcessing = true
            }
        },
        todayFocus = uiState.todayFocus,
        onSaveTodayFocus = { date, ids ->
            onAction(TaskUserAction.SaveTodayFocus(date, ids))
        },
        categories = catalog.categories,
        onToggleHabit = {
            onAction(TaskUserAction.ToggleHabitCompletion(it))
        },
        onOpenHabitCalendar = { dialogs.habitCalendarId = it.id },
        onTaskCompleted = { id, completed ->
            onAction(TaskUserAction.UpdateTaskCompletion(id, completed))
        },
        onTaskClick = navigation.onOpenEditTask,
        onPostponeTomorrow = { task ->
            onAction(
                TaskUserAction.RescheduleTask(
                    taskId = task.id,
                    targetDate = LocalDate.now().plusDays(1),
                ),
            )
        },
        onPostponeThisEvening = { task ->
            onAction(TaskUserAction.RescheduleTaskThisEvening(task.id))
        },
        onPlanUndatedToday = { task ->
            onAction(
                TaskUserAction.RescheduleTask(
                    taskId = task.id,
                    targetDate = LocalDate.now(),
                ),
            )
        },
        onPlanUndatedTomorrow = { task ->
            onAction(
                TaskUserAction.RescheduleTask(
                    taskId = task.id,
                    targetDate = LocalDate.now().plusDays(1),
                ),
            )
        },
        onRescheduleOverdueToToday = {
            onAction(TaskUserAction.RescheduleOverdueToToday)
        },
        onOpenWeeklyDistribution = {
            onAction(TaskUserAction.OpenWeeklyDistribution)
        },
        onRescheduleOverdueToTomorrow = {
            onAction(TaskUserAction.RescheduleOverdueToTomorrow)
        },
        onPromoteNote = { noteId ->
            onAction(TaskUserAction.PromoteNoteToTask(noteId))
        },
        onApplyRoutine = { slot ->
            onAction(TaskUserAction.ApplyRoutine(slot))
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
        onOpenNotebooks = onOpenNotebooks,
        onOpenLifeReview = { onAction(TaskUserAction.OpenLifeReview) },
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
        onOpenBackup = navigation.onOpenBackup,
        showBackupReminder = BackupFreshness.shouldRemind(
            hasUserData = uiState.activeTasks.isNotEmpty(),
            lastBackupAtEpochMillis = uiState.preferences.lastBackupAtEpochMillis,
            mutedUntilEpochMillis = uiState.preferences.backupReminderMutedUntilEpochMillis,
        ),
        lastBackupAtEpochMillis = uiState.preferences.lastBackupAtEpochMillis,
        onPostponeBackupReminder = {
            onSettingsAction(
                SettingsUserAction.MuteBackupReminder(BackupFreshness.POSTPONE_DAYS),
            )
        },
        onMuteBackupReminder = {
            onSettingsAction(
                SettingsUserAction.MuteBackupReminder(BackupFreshness.MUTE_DAYS),
            )
        },
        onOpenPlaceOuting = { dialogs.showPlaceOuting = true },
        showEveningWindDownCard = EveningWindDownRules.shouldOffer(
            hasOpenWork = uiState.todayHub.overdueTasks.any { !it.isCompleted } ||
                uiState.todayHub.todayTasks.any { !it.isCompleted } ||
                evening.visible.isNotEmpty(),
            today = evening.today,
            dismissedEpochDay = uiState.preferences.eveningWindDownDismissedEpochDay,
        ),
        onOpenEveningWindDown = { dialogs.showEveningWindDown = true },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    )
}

@Composable
internal fun HomeAreasContent(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    navigation: HomeScreenNavigation,
) {
    LifeAreasSection(
        categories = catalog.categories,
        tasks = uiState.activeTasks,
        projects = catalog.projects,
        goals = catalog.goals,
        habitCompletions = catalog.habitCompletions,
        onManageAreas = navigation.onOpenCategories,
        onTaskClick = navigation.onOpenEditTask,
        onOpenGoals = navigation.onOpenGoals,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    )
}

@Composable
internal fun HomeCalendarContent(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    navigation: HomeScreenNavigation,
    onAction: (TaskUserAction) -> Unit,
) {
    val useTwoPaneCalendar = currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)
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
