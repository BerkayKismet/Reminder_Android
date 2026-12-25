package com.example.lifeos.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.domain.TimeBlockPlanner
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.RescheduleTaskDateUseCase
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.TaskUserAction
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun WeeklySchedule(
    uiState: TaskUiState,
    onAction: (TaskUserAction) -> Unit,
    onOpenTask: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dates = remember(uiState.selectedDate) { TimeBlockPlanner.weekDates(uiState.selectedDate) }
    val tasks = remember(uiState.activeTasks, uiState.filteredWeekTasks) {
        val splitSourceIds = TaskPlanningRules.workPartSourceIds(uiState.activeTasks)
        uiState.filteredWeekTasks.filterNot { it.id in splitSourceIds }
    }
    val blocks = remember(tasks, dates) {
        dates.map { date -> TimeBlockPlanner.blocksForDay(tasks, date).groupBy { it.start.hour } }
    }
    val allDay = remember(tasks, dates) {
        dates.map { date -> TimeBlockPlanner.allDayEventsForDay(tasks, date) }
    }
    val locale = LocalConfiguration.current.locales[0]
    val dayFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE d MMM", locale) }
    val timeFormat = remember(locale) { DateTimeFormatter.ofPattern("HH:mm", locale) }
    var movingTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    val openBlock: (Task) -> Unit = { task ->
        when {
            uiState.selectionMode -> onAction(TaskUserAction.ToggleTaskSelection(task.id))
            RescheduleTaskDateUseCase.canMovePlanBlock(task) -> movingTaskId = task.id
            else -> onOpenTask(task)
        }
    }

    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { onAction(TaskUserAction.SelectDate(uiState.selectedDate.minusWeeks(1))) }) {
                Text(stringResource(R.string.plan_previous_week))
            }
            TextButton(onClick = { onAction(TaskUserAction.SelectDate(uiState.selectedDate.plusWeeks(1))) }) {
                Text(stringResource(R.string.plan_next_week))
            }
        }
        Text(
            text = stringResource(R.string.plan_week_range, dates.first().format(dayFormat), dates.last().format(dayFormat)),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(vertical = 8.dp),
        )

        Column(Modifier.horizontalScroll(rememberScrollState())) {
            Row(Modifier.height(IntrinsicSize.Min)) {
                Spacer(Modifier.width(58.dp))
                dates.forEach { day ->
                    WeekCell {
                        Text(day.format(dayFormat), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            if (allDay.any { it.isNotEmpty() }) {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    WeekAxisLabel(stringResource(R.string.plan_week_all_day))
                    allDay.forEach { events ->
                        WeekCell {
                            events.forEach { task ->
                                WeekTaskButton(
                                    task = task,
                                    selected = task.id in uiState.selectedTaskIds,
                                    onClick = { openBlock(task) },
                                )
                            }
                        }
                    }
                }
            }
            for (hour in 0..23) {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    WeekAxisLabel(LocalTime.of(hour, 0).format(timeFormat))
                    blocks.forEach { day ->
                        WeekCell {
                            day[hour].orEmpty().forEach { block ->
                                val end = if (block.endsAtDayBoundary) "24:00" else block.end.format(timeFormat)
                                WeekTaskButton(
                                    task = block.task,
                                    selected = block.task.id in uiState.selectedTaskIds,
                                    onClick = { openBlock(block.task) },
                                    time = stringResource(R.string.plan_week_range, block.start.format(timeFormat), end),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val movingTask = tasks.firstOrNull { it.id == movingTaskId }
    val planTime = movingTask?.planTime
    val originalDay = movingTask?.date
    if (movingTask != null && planTime != null && originalDay != null) {
        MovePlanBlockDialog(
            dates = dates,
            initialDay = originalDay.coerceIn(dates.first(), dates.last()),
            initialTime = planTime,
            dayFormat = dayFormat,
            onCancel = { movingTaskId = null },
            onConfirm = { day, time ->
                movingTaskId = null
                onAction(TaskUserAction.MovePlanBlock(movingTask.id, day, time))
            },
        )
    }
}

@Composable
private fun WeekAxisLabel(label: String) {
    Text(
        label,
        modifier = Modifier.width(58.dp).padding(top = 8.dp),
        style = MaterialTheme.typography.labelSmall,
    )
}

@Composable
private fun WeekCell(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .heightIn(min = 36.dp)
            .fillMaxHeight()
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            .padding(4.dp),
    ) {
        content()
    }
}

@Composable
private fun WeekTaskButton(task: Task, selected: Boolean, onClick: () -> Unit, time: String? = null) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column {
            time?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
            Text(task.title, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MovePlanBlockDialog(
    dates: List<LocalDate>,
    initialDay: LocalDate,
    initialTime: LocalTime,
    dayFormat: DateTimeFormatter,
    onCancel: () -> Unit,
    onConfirm: (LocalDate, LocalTime) -> Unit,
) {
    var dayIndex by rememberSaveable { mutableIntStateOf(dates.indexOf(initialDay)) }
    var showDays by remember { mutableStateOf(false) }
    val picker = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = DateFormat.is24HourFormat(LocalContext.current),
    )
    val day = dates[dayIndex]
    TimePickerDialog(
        title = stringResource(R.string.plan_block_move),
        onCancel = onCancel,
        onConfirm = { onConfirm(day, LocalTime.of(picker.hour, picker.minute)) },
    ) {
        Text(stringResource(R.string.plan_block_day), style = MaterialTheme.typography.labelMedium)
        Box {
            TextButton(onClick = { showDays = true }) { Text(day.format(dayFormat)) }
            DropdownMenu(expanded = showDays, onDismissRequest = { showDays = false }) {
                dates.forEachIndexed { index, date ->
                    DropdownMenuItem(
                        text = { Text(date.format(dayFormat)) },
                        onClick = {
                            dayIndex = index
                            showDays = false
                        },
                    )
                }
            }
        }
        TimePicker(state = picker)
    }
}
