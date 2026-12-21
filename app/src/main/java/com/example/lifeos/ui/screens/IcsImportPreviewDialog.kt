package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.backup.IcsImportPreview
import com.example.lifeos.domain.backup.IcsImportStatus
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun IcsImportPreviewDialog(
    preview: IcsImportPreview,
    previewChanged: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val groups = preview.entries.groupBy { it.status }
    val canImport = preview.entries.any { it.status != IcsImportStatus.DUPLICATE }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_ics_preview_title)) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (previewChanged) {
                    item { Text(stringResource(R.string.backup_ics_preview_changed)) }
                }
                if (preview.entries.isEmpty()) {
                    item { Text(stringResource(R.string.backup_ics_preview_empty)) }
                }
                IcsImportStatus.entries.forEach { status ->
                    val entries = groups[status].orEmpty()
                    item {
                        val label = when (status) {
                            IcsImportStatus.NEW -> R.string.backup_ics_preview_new_group
                            IcsImportStatus.CHANGED -> R.string.backup_ics_preview_changed_group
                            IcsImportStatus.DUPLICATE -> R.string.backup_ics_preview_duplicate_group
                        }
                        Text(stringResource(label, entries.size), style = MaterialTheme.typography.titleSmall)
                    }
                    items(entries) { entry ->
                        val event = entry.event
                        Column {
                            Text(event.title, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                formatIcsSchedule(
                                    event.date,
                                    event.time.takeIf { event.allDayEventDays == null },
                                    event.scheduleZoneId,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (event.allDayEventDays != null) {
                                Text(
                                    stringResource(R.string.backup_ics_preview_all_day, event.allDayEventDays),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            } else {
                                Text(
                                    stringResource(R.string.backup_ics_preview_duration, event.durationMinutes ?: 60),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (event.description.isNotBlank()) {
                                Text(event.description, style = MaterialTheme.typography.bodySmall)
                            }
                            entry.existing?.let { previous ->
                                val oldSchedule = previous.date?.let { date ->
                                    formatIcsSchedule(
                                        date,
                                        (previous.planTime ?: previous.notificationTime)
                                            .takeIf { previous.allDayEventDays == null },
                                        previous.scheduleZoneId,
                                    )
                                }.orEmpty()
                                Text(
                                    stringResource(R.string.backup_ics_preview_previous, previous.title, oldSchedule),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (previous.description != event.description) {
                                    Text(
                                        stringResource(
                                            R.string.backup_ics_preview_previous_description,
                                            previous.description.ifBlank { stringResource(R.string.backup_ics_preview_no_description) },
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = if (canImport) onConfirm else onDismiss) {
                Text(stringResource(if (canImport) R.string.backup_ics_confirm else R.string.backup_ics_close))
            }
        },
        dismissButton = {
            if (canImport) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.backup_ics_cancel))
                }
            }
        },
    )
}

private fun formatIcsSchedule(date: LocalDate, time: LocalTime?, zone: String?): String =
    listOfNotNull(
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
        time?.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
        zone,
    ).joinToString(" ")
