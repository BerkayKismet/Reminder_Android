package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.example.lifeos.domain.model.Task

@Composable
fun EveningWindDownDialog(
    openTasks: List<Task>,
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
                Text(
                    text = stringResource(R.string.evening_wind_down_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
            TextButton(onClick = onPostponeAllTomorrow) {
                Text(stringResource(R.string.evening_wind_down_all_tomorrow))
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
