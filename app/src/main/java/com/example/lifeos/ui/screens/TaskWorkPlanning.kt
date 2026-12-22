package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.domain.TaskPlanningRules.Suggestion
import com.example.lifeos.domain.WorkAvailability
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.scheduleZone
import com.example.lifeos.ui.TaskUserAction
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter


private val planningTimeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
internal fun TodayTaskPlanningSuggestion(
    tasks: List<Task>,
    onAction: (TaskUserAction) -> Unit,
    modifier: Modifier = Modifier,
    workAvailability: WorkAvailability = WorkAvailability(),
) {
    var dismissed by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val suggestions = remember(tasks) {
        val sourceIds = tasks.mapNotNull(Task::workPartSourceId).toSet()
        tasks.mapNotNull { task ->
            TaskPlanningRules.suggestion(task, task.id in sourceIds)?.let { task to it }
        }.sortedByDescending { (task, _) -> task.rescheduleCount }
    }
    val (task, suggestion) = suggestions.firstOrNull { (task, type) ->
        "${task.id}:${type.name}" !in dismissed
    } ?: return

    key(task.id, suggestion) {
        var splitOpen by rememberSaveable { mutableStateOf(false) }
        var busy by remember { mutableStateOf(false) }
        var failed by rememberSaveable { mutableStateOf(false) }
        val dismiss = { dismissed = ArrayList(dismissed + "${task.id}:${suggestion.name}") }
        val finish: (Boolean) -> Unit = { success ->
            busy = false
            failed = !success
            if (success) dismiss()
        }
        val slot = if (suggestion == Suggestion.CHANGE_TIME) {
            TaskPlanningRules.alternateSlot(task, LocalDateTime.now(task.scheduleZone()), tasks, workAvailability)
        } else null
        val slotLabel = slot?.let {
            stringResource(
                R.string.task_planning_slot,
                projectDateLabel(it.toLocalDate()),
                it.toLocalTime().format(planningTimeFormat),
            )
        }

        OutlinedCard(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(R.string.task_planning_suggestion), style = MaterialTheme.typography.titleSmall)
                Text(task.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (suggestion == Suggestion.SPLIT) {
                        stringResource(R.string.task_planning_split_suggestion, task.rescheduleCount)
                    } else if (slotLabel != null) {
                        stringResource(R.string.task_planning_time_suggestion, task.rescheduleCount, slotLabel)
                    } else {
                        stringResource(R.string.work_availability_no_suggestion)
                    },
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        enabled = !busy && (suggestion == Suggestion.SPLIT || slot != null),
                        onClick = {
                            if (suggestion == Suggestion.SPLIT) {
                                splitOpen = true
                            } else if (slot != null) {
                                busy = true
                                failed = false
                                onAction(TaskUserAction.ApplyAlternateTaskTime(task, slot, finish))
                            }
                        },
                    ) {
                        Text(stringResource(if (suggestion == Suggestion.SPLIT) {
                            R.string.task_planning_preview
                        } else {
                            R.string.task_planning_apply_time
                        }))
                    }
                    TextButton(enabled = !busy, onClick = dismiss) {
                        Text(stringResource(R.string.task_planning_dismiss))
                    }
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            failed = false
                            onAction(TaskUserAction.MutePlanningSuggestion(task.id, suggestion, finish))
                        },
                    ) { Text(stringResource(R.string.task_planning_mute)) }
                }
                if (failed) PlanningError()
            }
        }

        if (splitOpen) {
            SplitTaskWorkDialog(task, onAction, onDismiss = { splitOpen = false }, onSaved = dismiss)
        }
    }
}

@Composable
internal fun SplitTaskWorkDialog(
    task: Task,
    onAction: (TaskUserAction) -> Unit,
    onDismiss: () -> Unit,
    onSaved: () -> Unit = {},
) {
    val minutes = task.estimatedMinutes ?: return
    val today = LocalDate.now()
    var startDay by rememberSaveable(task.id) { mutableLongStateOf(today.toEpochDay()) }
    var count by rememberSaveable(task.id) { mutableIntStateOf(TaskPlanningRules.MIN_PARTS) }
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val start = LocalDate.ofEpochDay(startDay)
    val parts = TaskPlanningRules.split(task, start, count)
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.task_planning_split)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(task.title, style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.task_planning_split_help))
                ProjectPlanDate(R.string.task_planning_start, start, enabled = !saving) {
                    startDay = it.toEpochDay()
                    failed = false
                }
                Text(stringResource(R.string.task_planning_part_count))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in TaskPlanningRules.MIN_PARTS..TaskPlanningRules.MAX_PARTS) {
                        FilterChip(
                            selected = option == count,
                            enabled = !saving,
                            onClick = { count = option },
                            label = { Text(option.toString()) },
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                }
                parts.forEach { part ->
                    Text(stringResource(R.string.task_planning_part, projectDateLabel(part.date), part.minutes))
                }
                if (start < today) Text(stringResource(R.string.task_planning_past_date))
                if (failed) PlanningError()
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && start >= today && parts.isNotEmpty(),
                onClick = {
                    saving = true
                    failed = false
                    onAction(TaskUserAction.SplitTaskWork(task.id, start, count, minutes) { success ->
                        saving = false
                        failed = !success
                        if (success) {
                            onDismiss()
                            onSaved()
                        }
                    })
                },
            ) { Text(stringResource(R.string.task_planning_create_parts)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun PlanningError() {
    Text(stringResource(R.string.task_planning_failed), color = MaterialTheme.colorScheme.error)
}
