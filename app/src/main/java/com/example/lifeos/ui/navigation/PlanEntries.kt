package com.example.lifeos.ui.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.lifeos.domain.CommandPaletteItem
import com.example.lifeos.domain.GlobalSearchHitType
import com.example.lifeos.domain.PlanInterval
import com.example.lifeos.R
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.catalog.CatalogUserAction
import com.example.lifeos.ui.HomeTab
import com.example.lifeos.ui.journal.JournalUserAction
import com.example.lifeos.ui.screens.HomeScreen
import com.example.lifeos.ui.screens.PlanAvailabilityDialog
import com.example.lifeos.ui.screens.SearchScreen
import com.example.lifeos.ui.settings.SettingsUserAction
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import java.time.LocalDateTime

internal fun EntryProviderScope<NavKey>.planEntries(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    navigationState: NavigationState,
    navigator: Navigator,
    homeNavigation: HomeScreenNavigation,
    moreNavigation: MoreScreenNavigation,
    snackbarHostState: SnackbarHostState,
    onAction: (TaskUserAction) -> Unit,
    onSettingsAction: (SettingsUserAction) -> Unit,
    onCatalogAction: (CatalogUserAction) -> Unit,
    onJournalAction: (JournalUserAction) -> Unit,
) {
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
    entry<TodayRoute> {
        HomeScreen(
            uiState = uiState,
            catalog = catalog,
            homeTab = HomeTab.TODAY,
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
            moreNavigation = moreNavigation,
            onAction = onAction,
            onSettingsAction = onSettingsAction,
            onCatalogAction = onCatalogAction,
            onJournalAction = onJournalAction,
            snackbarHostState = snackbarHostState,
            navigation = homeNavigation,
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
}
