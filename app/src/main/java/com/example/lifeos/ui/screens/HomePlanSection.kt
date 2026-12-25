package com.example.lifeos.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.PlanPane
import com.example.lifeos.ui.TaskSortOrder
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.components.AgendaSection
import com.example.lifeos.ui.components.CalendarView
import com.example.lifeos.ui.components.TaskList
import java.time.LocalDate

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
            showProgress = false,
            useCard = false,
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
    modifier: Modifier = Modifier,
    showClearNarrowingFilters: Boolean = false,
    onClearNarrowingFilters: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (filtersExpanded || searchQuery.isNotBlank()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                modifier = Modifier.fillMaxWidth(),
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
        } else if (activeFilterCount > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.filters_active, activeFilterCount),
                    style = MaterialTheme.typography.labelLarge,
                )
                TextButton(onClick = onClearNarrowingFilters) {
                    Text(stringResource(R.string.search_clear_narrowing_filters))
                }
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
