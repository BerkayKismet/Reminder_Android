package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.EveningPreparation
import com.example.lifeos.domain.EveningPreparationReason
import com.example.lifeos.domain.model.Task

@Composable
fun EveningWindDownDialog(
    openTasks: List<Task>,
    preparations: List<EveningPreparation>,
    onMovePreparation: (Task) -> Unit,
    onSkipPreparation: (Task) -> Unit,
    onPostponeAllTomorrow: () -> Unit,
    onPostponeTaskTomorrow: (Task) -> Unit,
    onOpenJournal: () -> Unit,
    onDismissForToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismissForToday,
        modifier = modifier,
        title = { Text(stringResource(R.string.evening_wind_down_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (preparations.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.evening_preparation_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    preparations.forEach { preparation ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(preparation.task.title, style = MaterialTheme.typography.bodyLarge)
                            preparation.reasons.forEach { reason ->
                                val label = when (reason) {
                                    EveningPreparationReason.FIRST_EVENT -> stringResource(
                                        R.string.evening_preparation_event,
                                        preparation.eventTitle.orEmpty(),
                                    )
                                    EveningPreparationReason.DEADLINE ->
                                        stringResource(R.string.evening_preparation_deadline)
                                    EveningPreparationReason.FOLLOW_UP ->
                                        stringResource(R.string.evening_preparation_follow_up)
                                }
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row {
                                TextButton(onClick = { onMovePreparation(preparation.task) }) {
                                    Text(stringResource(R.string.evening_preparation_move))
                                }
                                TextButton(onClick = { onSkipPreparation(preparation.task) }) {
                                    Text(stringResource(R.string.evening_preparation_skip))
                                }
                            }
                        }
                    }
                }
                if (openTasks.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.evening_wind_down_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                openTasks.take(12).forEach { task ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        TextButton(onClick = { onPostponeTaskTomorrow(task) }) {
                            Text(stringResource(R.string.reschedule_tomorrow))
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (openTasks.isNotEmpty()) {
                TextButton(onClick = onPostponeAllTomorrow) {
                    Text(stringResource(R.string.evening_wind_down_all_tomorrow))
                }
            }
        },
        dismissButton = {
            Column {
                TextButton(onClick = onOpenJournal) {
                    Text(stringResource(R.string.evening_wind_down_journal))
                }
                TextButton(onClick = onDismissForToday) {
                    Text(stringResource(R.string.evening_wind_down_dismiss))
                }
            }
        },
    )
}
