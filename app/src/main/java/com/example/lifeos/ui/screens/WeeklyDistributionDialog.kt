package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.WeeklyDistributionPlanner
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.WeeklyDistributionState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun WeeklyDistributionDialog(
    overdueTasks: List<Task>,
    dailyCapacityMinutes: Int,
    state: WeeklyDistributionState,
    onAction: (TaskUserAction) -> Unit,
) {
    var selectedIds by rememberSaveable { mutableStateOf(longArrayOf()) }
    val today = LocalDate.now()
    val candidates = overdueTasks.filter { WeeklyDistributionPlanner.canDistribute(it, today) }
    val selection = candidates.map { it.id }.filter { it in selectedIds }.toSet()
    val preview = state.preview
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)

    AlertDialog(
        onDismissRequest = { onAction(TaskUserAction.CloseWeeklyDistribution) },
        title = { Text(stringResource(R.string.weekly_distribution_title)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.busy) {
                    item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
                }
                state.error?.let { error ->
                    item {
                        Text(
                            stringResource(
                                when (error) {
                                    WeeklyDistributionState.Error.STALE -> R.string.weekly_distribution_stale
                                    WeeklyDistributionState.Error.RETRY -> R.string.weekly_distribution_retry
                                },
                            ),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                if (preview == null) {
                    item {
                        Text(stringResource(R.string.weekly_distribution_instructions, dailyCapacityMinutes))
                    }
                    if (candidates.isEmpty()) {
                        item { Text(stringResource(R.string.weekly_distribution_empty)) }
                    }
                    items(candidates, key = { it.id }) { task ->
                        val checked = task.id in selection
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(
                                    value = checked,
                                    enabled = !state.busy,
                                    role = Role.Checkbox,
                                    onValueChange = {
                                        selectedIds = if (it) selectedIds + task.id else
                                            selectedIds.filterNot { id -> id == task.id }.toLongArray()
                                    },
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null, enabled = !state.busy)
                            Text(task.title, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                } else {
                    items(preview.placements, key = { it.task.id }) { (task, interval) ->
                        Column {
                            Text(task.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(
                                    R.string.weekly_distribution_slot,
                                    interval.start.format(dateFormat),
                                    interval.start.format(timeFormat),
                                    interval.end.format(timeFormat),
                                ),
                            )
                        }
                    }
                    if (preview.unplaced.isNotEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.weekly_distribution_unplaced),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        items(preview.unplaced, key = { it.id }) { task -> Text(task.title) }
                    }
                }
            }
        },
        confirmButton = {
            if (preview == null) {
                TextButton(
                    onClick = { onAction(TaskUserAction.PreviewWeeklyDistribution(selection)) },
                    enabled = selection.isNotEmpty() && !state.busy,
                ) { Text(stringResource(R.string.weekly_distribution_preview)) }
            } else {
                TextButton(
                    onClick = { onAction(TaskUserAction.ApplyWeeklyDistribution) },
                    enabled = preview.placements.isNotEmpty() && !state.busy,
                ) { Text(stringResource(R.string.weekly_distribution_apply)) }
            }
        },
        dismissButton = {
            Row {
                if (preview != null) {
                    TextButton(
                        onClick = { onAction(TaskUserAction.EditWeeklyDistribution) },
                        enabled = !state.busy,
                    ) { Text(stringResource(R.string.weekly_distribution_edit)) }
                }
                TextButton(
                    onClick = { onAction(TaskUserAction.CloseWeeklyDistribution) },
                    enabled = !state.busy,
                ) { Text(stringResource(android.R.string.cancel)) }
            }
        },
    )
}
