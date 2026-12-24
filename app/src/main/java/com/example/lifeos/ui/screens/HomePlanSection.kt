package com.example.lifeos.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.PlanPane
import com.example.lifeos.ui.TaskSortOrder
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.ui.components.AgendaSection
import com.example.lifeos.ui.components.CalendarView
import com.example.lifeos.ui.components.TaskList
import com.example.lifeos.ui.components.TimeBlocksSection
import com.example.lifeos.ui.components.WeeklyDensityRow
import java.time.LocalDate

@Composable
internal fun CreateKindMenuItem(
    labelRes: Int,
    kind: LifeItemKind,
    onSelect: (LifeItemKind) -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(labelRes)) },
        onClick = { onSelect(kind) },
    )
}

@Composable
internal fun PlanTabContent(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    onAction: (TaskUserAction) -> Unit,
    onOpenEditTask: (Task) -> Unit,
    onOpenFocus: (Task) -> Unit,
    useTwoPaneCalendar: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val panes = PlanPane.entries
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            panes.forEachIndexed { index, pane ->
                SegmentedButton(
                    selected = uiState.planPane == pane,
                    onClick = { onAction(TaskUserAction.SetPlanPane(pane)) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = panes.size,
                    ),
                    label = {
                        Text(
                            text = stringResource(
                                when (pane) {
                                    PlanPane.CALENDAR -> R.string.plan_pane_calendar
                                    PlanPane.AGENDA -> R.string.plan_pane_agenda
                                    PlanPane.WEEK -> R.string.plan_pane_week
                                },
                            ),
                        )
                    },
                )
            }
        }

        PlanDailyCapacity(
            date = uiState.selectedDate,
            tasks = uiState.activeTasks,
            availableMinutes = uiState.planDailyCapacityMinutes,
            workMinutes = uiState.preferences.workAvailability.windowsOn(uiState.selectedDate)?.sumOf { it.minutes },
            onAvailableMinutesChange = { onAction(TaskUserAction.SetPlanDailyCapacity(it)) },
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        var showWorkHours by rememberSaveable { mutableStateOf(false) }
        TextButton(
            onClick = { showWorkHours = true },
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            Text(stringResource(R.string.work_availability_title))
        }
        if (showWorkHours) {
            WorkAvailabilityDialog(
                initialDate = uiState.selectedDate,
                availability = uiState.preferences.workAvailability,
                onAction = onAction,
                onClose = { showWorkHours = false },
            )
        }

        var showAvailability by rememberSaveable { mutableStateOf(false) }
        TextButton(
            onClick = { showAvailability = true },
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            Text(stringResource(R.string.plan_availability_title))
        }
        if (showAvailability) {
            PlanAvailabilityDialog(
                initialDate = uiState.selectedDate,
                workAvailability = uiState.preferences.workAvailability,
                tasks = uiState.activeTasks,
                onClose = { showAvailability = false },
            )
        }

        TextButton(
            enabled = uiState.selectedDate >= LocalDate.now(),
            onClick = { onAction(TaskUserAction.OpenDayRecovery(uiState.selectedDate)) },
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            Text(stringResource(R.string.day_recovery_title))
        }
        uiState.dayRecovery?.let { DayRecoveryDialog(it, onAction) }

        when (uiState.planPane) {
            PlanPane.CALENDAR -> {
                CalendarDestination(
                    uiState = uiState,
                    catalog = catalog,
                    onAction = onAction,
                    onOpenEditTask = onOpenEditTask,
                    onOpenFocus = onOpenFocus,
                    useTwoPane = useTwoPaneCalendar,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            PlanPane.WEEK -> {
                WeeklySchedule(
                    uiState = uiState,
                    onAction = onAction,
                    onOpenTask = onOpenEditTask,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            PlanPane.AGENDA -> {
                AgendaSection(
                    tasks = uiState.filteredUpcomingTasks,
                    overdueTasks = uiState.filteredOverdueTasks,
                    categories = catalog.categories,
                    onTaskCompleted = { id, completed ->
                        onAction(TaskUserAction.UpdateTaskCompletion(id, completed))
                    },
                    onTaskDeleted = { onAction(TaskUserAction.DeleteTask(it)) },
                    onTaskDeletedCompletely = {
                        onAction(TaskUserAction.DeleteTaskCompletely(it))
                    },
                    onTaskSkipped = { onAction(TaskUserAction.SkipOccurrence(it)) },
                    onTaskClick = onOpenEditTask,
                    onTaskFocus = onOpenFocus,
                    onTaskLongClick = { (id) ->
                        onAction(TaskUserAction.EnterSelectionMode(id))
                    },
                    onTaskStarred = {
                        onAction(TaskUserAction.ToggleTaskStarred(it))
                    },
                    onOpenReminder = { onAction(TaskUserAction.OpenReminder(it)) },
                    onTaskPostponeThisEvening = { (id) ->
                        onAction(TaskUserAction.RescheduleTaskThisEvening(id))
                    },
                    onTaskCopyToDate = { task, date ->
                        onAction(TaskUserAction.CopyTaskToDate(task.id, date))
                    },
                    selectionMode = uiState.selectionMode,
                    selectedTaskIds = uiState.selectedTaskIds,
                    onSelectionToggle = {
                        onAction(TaskUserAction.ToggleTaskSelection(it))
                    },
                    onSubTaskCompleted = { taskId, subTaskId, completed ->
                        onAction(
                            TaskUserAction.UpdateSubTaskCompletion(
                                taskId = taskId,
                                subTaskId = subTaskId,
                                isCompleted = completed,
                            ),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun CalendarDestination(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    onAction: (TaskUserAction) -> Unit,
    onOpenEditTask: (Task) -> Unit,
    onOpenFocus: (Task) -> Unit,
    useTwoPane: Boolean,
    modifier: Modifier = Modifier,
) {
    val timeBlockTasks = remember(uiState.activeTasks, uiState.filteredTasks) {
        val splitSourceIds = TaskPlanningRules.workPartSourceIds(uiState.activeTasks)
        uiState.filteredTasks.filterNot { it.id in splitSourceIds }
    }

    @Composable
    fun TaskPane(listModifier: Modifier) {
        TaskList(
            tasks = uiState.filteredTasks,
            onTaskCompleted = { id, completed ->
                onAction(TaskUserAction.UpdateTaskCompletion(id, completed))
            },
            onTaskDeleted = { onAction(TaskUserAction.DeleteTask(it)) },
            onTaskDeletedCompletely = {
                onAction(TaskUserAction.DeleteTaskCompletely(it))
            },
            onTaskSkipped = { onAction(TaskUserAction.SkipOccurrence(it)) },
            onTaskClick = onOpenEditTask,
            onTaskFocus = onOpenFocus,
            onTaskLongClick = { (id) ->
                onAction(TaskUserAction.EnterSelectionMode(id))
            },
            onTaskStarred = {
                onAction(TaskUserAction.ToggleTaskStarred(it))
            },
            onOpenReminder = { onAction(TaskUserAction.OpenReminder(it)) },
            onTaskPostponeThisEvening = { (id) ->
                onAction(TaskUserAction.RescheduleTaskThisEvening(id))
            },
            onTaskCopyToDate = { task, date ->
                onAction(TaskUserAction.CopyTaskToDate(task.id, date))
            },
            selectionMode = uiState.selectionMode,
            selectedTaskIds = uiState.selectedTaskIds,
            onSelectionToggle = {
                onAction(TaskUserAction.ToggleTaskSelection(it))
            },
            onSubTaskCompleted = { taskId, subTaskId, completed ->
                onAction(
                    TaskUserAction.UpdateSubTaskCompletion(
                        taskId = taskId,
                        subTaskId = subTaskId,
                        isCompleted = completed,
                    ),
                )
            },
            reorderEnabled = (uiState.sortOrder == TaskSortOrder.MANUAL) &&
                (!uiState.selectionMode),
            onReorder = { onAction(TaskUserAction.ReorderTasks(it)) },
            categories = catalog.categories,
            modifier = listModifier,
        )
    }

    if (useTwoPane) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CalendarView(
                    selectedDate = uiState.selectedDate,
                    onDateSelected = { onAction(TaskUserAction.SelectDate(it)) },
                    taskDates = uiState.taskDates,
                    eventDates = uiState.eventDates,
                    overdueDates = uiState.overdueDates,
                    specialDayDatesIn = { catalog.specialDaysIn(it).keys },
                ) { onAction(TaskUserAction.MonthChanged(it)) }
                SelectedSpecialDays(catalog, uiState.selectedDate)
                WeeklyDensityRow(
                    tasks = uiState.activeTasks,
                    anchorDate = uiState.selectedDate,
                )
                TimeBlocksSection(tasks = timeBlockTasks, date = uiState.selectedDate)
            }
            TaskPane(Modifier.weight(1f))
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CalendarView(
                selectedDate = uiState.selectedDate,
                onDateSelected = { onAction(TaskUserAction.SelectDate(it)) },
                taskDates = uiState.taskDates,
                eventDates = uiState.eventDates,
                overdueDates = uiState.overdueDates,
                specialDayDatesIn = { catalog.specialDaysIn(it).keys },
                onMonthChanged = { onAction(TaskUserAction.MonthChanged(it)) },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            SelectedSpecialDays(catalog, uiState.selectedDate, Modifier.padding(horizontal = 20.dp))
            WeeklyDensityRow(
                tasks = uiState.activeTasks,
                anchorDate = uiState.selectedDate,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            TimeBlocksSection(
                tasks = timeBlockTasks,
                date = uiState.selectedDate,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            TaskPane(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            )
        }
    }
}

@Composable
private fun SelectedSpecialDays(catalog: CatalogUiState, date: LocalDate, modifier: Modifier = Modifier) {
    val days = catalog.specialDaysIn(date.year)[date].orEmpty()
    if (days.isEmpty()) return

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.person_special_days), style = MaterialTheme.typography.titleSmall)
        days.forEach { (person, day) ->
            Text(stringResource(R.string.person_detail_pair, person.displayName, specialDayTitle(day, date)))
        }
    }
}

@Composable
internal fun SearchAndFilterSection(
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    filtersExpanded: Boolean,
    activeFilterCount: Int,
    onToggleFilters: () -> Unit,
    modifier: Modifier = Modifier,
    showClearNarrowingFilters: Boolean = false,
    onClearNarrowingFilters: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_tasks),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        .copy(alpha = 0.35f),
                ),
            )
            IconButton(
                onClick = onToggleFilters,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        if (filtersExpanded || (activeFilterCount > 0)) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                    ),
            ) {
                Icon(
                    imageVector = if (filtersExpanded) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Outlined.Tune
                    },
                    contentDescription = if (activeFilterCount > 0) {
                        stringResource(R.string.filters_active, activeFilterCount)
                    } else {
                        stringResource(R.string.filters_label)
                    },
                    tint = if (filtersExpanded || (activeFilterCount > 0)) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }

        if (showClearNarrowingFilters) {
            Text(
                text = stringResource(R.string.search_no_results_with_filters),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onClearNarrowingFilters) {
                Text(stringResource(R.string.search_clear_narrowing_filters))
            }
        }

        AnimatedVisibility(
            visible = filtersExpanded,
            enter = fadeIn() + slideInVertically { -it / 4 },
            exit = fadeOut() + slideOutVertically { -it / 4 },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                content()
            }
        }
    }
}
