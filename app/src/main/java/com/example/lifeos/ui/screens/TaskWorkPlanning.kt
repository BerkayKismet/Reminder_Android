package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.scheduleZone
import com.example.lifeos.ui.TaskUserAction
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter


private val planningTimeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
internal fun TodayTaskPlanningSuggestion(
    tasks: List<Task>,
    onAction: (TaskUserAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dismissed by rememberSaveable { mutableStateOf(emptyList<String>()) }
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
        var busy by remember { mutableStateOf(false) }
        var failed by rememberSaveable { mutableStateOf(false) }
        val dismiss = { dismissed = dismissed + "${task.id}:${suggestion.name}" }
        val finish: (Boolean) -> Unit = { success ->
            busy = false
            failed = !success
            if (success) dismiss()
        }
        val slot = TaskPlanningRules.alternateSlot(task, LocalDateTime.now(task.scheduleZone()))
        val slotLabel = stringResource(
            R.string.task_planning_slot,
            projectDateLabel(slot.toLocalDate()),
            slot.toLocalTime().format(planningTimeFormat),
        )

        OutlinedCard(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(R.string.task_planning_suggestion), style = MaterialTheme.typography.titleSmall)
                Text(task.title, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.task_planning_time_suggestion, task.rescheduleCount, slotLabel))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            failed = false
                            onAction(TaskUserAction.ApplyAlternateTaskTime(task, slot, finish))
                        },
                    ) {
                        Text(stringResource(R.string.task_planning_apply_time))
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
    }
}

@Composable
private fun PlanningError() {
    Text(stringResource(R.string.task_planning_failed), color = MaterialTheme.colorScheme.error)
}
