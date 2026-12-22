package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.PlanAvailabilityFinder
import com.example.lifeos.domain.SearchMoveCommand
import com.example.lifeos.domain.SearchMoveCommandRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.scheduleZone
import com.example.lifeos.domain.usecase.PlanBlockMove
import java.time.format.DateTimeFormatter

@Composable
internal fun SearchMoveResults(
    command: SearchMoveCommand,
    tasks: List<Task>,
    projectTitles: Map<Long, String>,
    onMove: (PlanBlockMove) -> Unit,
) {
    val candidates = remember(command, tasks) { SearchMoveCommandRules.candidates(command, tasks) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    if (candidates.isEmpty()) {
        Text(stringResource(R.string.search_move_no_matches), Modifier.padding(16.dp))
        return
    }
    LazyColumn {
        item {
            Text(stringResource(R.string.search_move_select), Modifier.padding(16.dp))
        }
        items(candidates, key = Task::id) { task ->
            TextButton(onClick = { selectedId = task.id }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Text(task.title)
                    Text(
                        listOfNotNull(task.planLabel(), task.projectId?.let(projectTitles::get))
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (candidates.size > 1) {
                        Text(
                            stringResource(R.string.search_move_record_id, task.id),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }

    val selected = candidates.firstOrNull { it.id == selectedId } ?: return
    val move = remember(command, selected) { SearchMoveCommandRules.preview(command, selected) }
    val conflicts = remember(move, tasks) { PlanAvailabilityFinder.conflictsFor(move.after, tasks) }
    val hasChange = move.before.date != move.after.date || move.before.planTime != move.after.planTime
    AlertDialog(
        onDismissRequest = { selectedId = null },
        title = { Text(stringResource(R.string.search_move_preview, selected.title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.search_move_before, move.before.planLabel()))
                Text(stringResource(R.string.search_move_after, move.after.planLabel()))
                MoveNotificationEffect(move)
                selected.deadlineDate?.let {
                    Text(stringResource(R.string.search_move_deadline, it.format(DateTimeFormatter.ISO_DATE)))
                }
                Text(
                    if (conflicts.isEmpty()) stringResource(R.string.search_move_no_conflicts)
                    else stringResource(R.string.search_move_conflicts, conflicts.joinToString { it.title }),
                )
                if (!hasChange) Text(stringResource(R.string.search_move_same_time))
            }
        },
        confirmButton = {
            TextButton(
                enabled = hasChange,
                onClick = {
                    selectedId = null
                    onMove(move)
                },
            ) { Text(stringResource(R.string.search_move_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = { selectedId = null }) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun MoveNotificationEffect(move: PlanBlockMove) {
    val before = move.before
    val after = move.after
    val message = when {
        before.hasLocationContextTrigger -> stringResource(R.string.search_move_location_notification)
        !before.hasNotification -> stringResource(R.string.search_move_notifications_off)
        before.date == after.date && before.notificationTime == after.notificationTime ->
            stringResource(R.string.search_move_notification_same, after.notificationLabel())
        else -> stringResource(
            R.string.search_move_notification_change,
            before.notificationLabel(),
            after.notificationLabel(),
        )
    }
    Text(message)
}

private val moveDateTimeFormat = DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm")

private fun Task.planLabel(): String =
    requireNotNull(date).atTime(requireNotNull(planTime)).format(moveDateTimeFormat) + zoneLabel()

private fun Task.notificationLabel(): String =
    requireNotNull(date).atTime(notificationTime).format(moveDateTimeFormat) + zoneLabel()

private fun Task.zoneLabel(): String = scheduleZoneId?.let { " (${scheduleZone().id})" }.orEmpty()
