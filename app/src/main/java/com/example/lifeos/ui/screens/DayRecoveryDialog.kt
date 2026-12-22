package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.DayRecoveryReason
import com.example.lifeos.domain.TimeBlockPlanner
import com.example.lifeos.ui.DayRecoveryState
import com.example.lifeos.ui.TaskUserAction
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun DayRecoveryDialog(state: DayRecoveryState, onAction: (TaskUserAction) -> Unit) {
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val timeFormat = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val preview = state.preview
    val resultsCurrent = preview != null && preview.selectedIds == state.selectedIds && !state.stale
    AlertDialog(
        onDismissRequest = { onAction(TaskUserAction.CloseDayRecovery) },
        title = { Text(stringResource(R.string.day_recovery_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(state.date.format(dateFormat), style = MaterialTheme.typography.titleSmall)
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (state.stale || state.failed) {
                    Text(
                        stringResource(if (state.stale) R.string.weekly_distribution_stale else R.string.weekly_distribution_retry),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (preview != null) {
                    if (preview.candidates.isEmpty()) Text(stringResource(R.string.day_recovery_empty))
                    val missing = (state.selectedIds - preview.candidates.map { it.task.id }.toSet()).size
                    if (missing > 0) Text(stringResource(R.string.day_recovery_missing, missing))
                    preview.candidates.filter { !it.pinned && it.prerequisites.isEmpty() }.forEach { candidate ->
                        val checked = candidate.task.id in state.selectedIds
                        Row(
                            modifier = Modifier.fillMaxWidth().toggleable(
                                value = checked,
                                enabled = !state.busy,
                                role = Role.Checkbox,
                                onValueChange = { onAction(TaskUserAction.ToggleDayRecoveryTask(candidate.task.id)) },
                            ).padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null, enabled = !state.busy)
                            Column {
                                Text(candidate.task.title, style = MaterialTheme.typography.titleSmall)
                                val time = TimeBlockPlanner.timedBlockStart(candidate.task)?.format(timeFormat).orEmpty()
                                Text(stringResource(R.string.day_recovery_conflict, time, candidate.conflicts.joinToString { it.title }))
                            }
                        }
                    }
                    Text(stringResource(R.string.day_recovery_gaps), style = MaterialTheme.typography.titleSmall)
                    if (preview.gaps.isEmpty()) Text(stringResource(R.string.day_recovery_no_gaps))
                    preview.gaps.forEach { Text(it.display(timeFormat)) }

                    if (resultsCurrent && preview.placements.isNotEmpty()) {
                        Text(stringResource(R.string.day_recovery_proposals), style = MaterialTheme.typography.titleSmall)
                        preview.placements.forEach { (task, slot) ->
                            Text(task.title, style = MaterialTheme.typography.titleSmall)
                            Text("${slot.start.toLocalDate().format(dateFormat)} · ${slot.display(timeFormat)}")
                        }
                    }
                    val unavailable = preview.candidates.mapNotNull { candidate ->
                        val reason = preview.unplaced[candidate.task.id] ?: return@mapNotNull null
                        if (resultsCurrent || candidate.pinned || candidate.prerequisites.isNotEmpty()) candidate to reason else null
                    }
                    if (unavailable.isNotEmpty()) {
                        Text(stringResource(R.string.weekly_distribution_unplaced), style = MaterialTheme.typography.titleSmall)
                        unavailable.forEach { (candidate, reason) ->
                            Text(candidate.task.title, style = MaterialTheme.typography.titleSmall)
                            Text(when (reason) {
                                DayRecoveryReason.PINNED -> stringResource(R.string.day_recovery_pinned)
                                DayRecoveryReason.PREREQUISITE -> stringResource(
                                    R.string.day_recovery_prerequisite, candidate.prerequisites.joinToString { it.title },
                                )
                                DayRecoveryReason.DEADLINE -> stringResource(R.string.day_recovery_deadline)
                                DayRecoveryReason.NO_SPACE -> stringResource(R.string.day_recovery_no_space)
                            })
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (resultsCurrent && preview.placements.isNotEmpty()) {
                TextButton(enabled = !state.busy, onClick = { onAction(TaskUserAction.ApplyDayRecovery) }) {
                    Text(stringResource(R.string.weekly_distribution_apply))
                }
            } else if (!resultsCurrent || state.failed) {
                TextButton(enabled = !state.busy, onClick = { onAction(TaskUserAction.RefreshDayRecovery) }) {
                    Text(stringResource(if (state.stale || state.failed) R.string.day_recovery_refresh else R.string.weekly_distribution_preview))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !state.busy, onClick = { onAction(TaskUserAction.CloseDayRecovery) }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
