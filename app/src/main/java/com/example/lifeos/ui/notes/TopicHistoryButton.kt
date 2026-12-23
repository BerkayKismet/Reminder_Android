package com.example.lifeos.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TopicHistoryEntry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.attachment.AttachmentPreviewDialog
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun TopicHistoryButton(
    entries: @Composable () -> List<TopicHistoryEntry>?,
    onUnlink: (Task, (Boolean) -> Unit) -> Unit,
    onOpenRecord: (Task) -> Unit,
) {
    var showHistory by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { showHistory = true }) { Text(stringResource(R.string.topic_history)) }
    if (showHistory) {
        TopicHistoryDialog(
            entries = entries(),
            onDismiss = { showHistory = false },
            onUnlink = onUnlink,
            onOpenRecord = {
                showHistory = false
                onOpenRecord(it)
            },
        )
    }
}

@Composable
private fun TopicHistoryDialog(
    entries: List<TopicHistoryEntry>?,
    onDismiss: () -> Unit,
    onUnlink: (Task, (Boolean) -> Unit) -> Unit,
    onOpenRecord: (Task) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    val formatter = remember(locale, zone) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).withZone(zone)
    }
    var attachmentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var unlinking by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val dismiss = { if (!unlinking) onDismiss() }

    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.topic_history)) },
        text = {
            Column {
                if (failed) Text(stringResource(R.string.note_link_failed), color = MaterialTheme.colorScheme.error)
                if (entries == null) Text(stringResource(R.string.topic_history_loading))
                if (entries?.isEmpty() == true) Text(stringResource(R.string.topic_history_empty))
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries.orEmpty(), key = { it.rowKey }) { entry ->
                        TopicHistoryRow(
                            entry = entry,
                            date = formatter.format(entry.date),
                            enabled = !unlinking,
                            onOpen = {
                                when (entry) {
                                    is TopicHistoryEntry.Record -> onOpenRecord(entry.task)
                                    is TopicHistoryEntry.File -> attachmentId = entry.attachment.id
                                }
                            },
                            onUnlink = { link ->
                                unlinking = true
                                failed = false
                                onUnlink(link) { success ->
                                    unlinking = false
                                    failed = !success
                                }
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !unlinking, onClick = dismiss) { Text(stringResource(R.string.ok)) }
        },
    )
    entries.orEmpty().filterIsInstance<TopicHistoryEntry.File>().find { it.attachment.id == attachmentId }
        ?.attachment?.let { attachment ->
            key(attachment.id, attachment.relativePath, attachment.mimeType) {
                AttachmentPreviewDialog(
                    attachment = attachment,
                    onCropSaved = { attachmentId = it },
                    onDismiss = { attachmentId = null },
                )
            }
        }
}

@Composable
private fun TopicHistoryRow(
    entry: TopicHistoryEntry,
    date: String,
    enabled: Boolean,
    onOpen: () -> Unit,
    onUnlink: (Task) -> Unit,
) {
    val title = when (entry) {
        is TopicHistoryEntry.Record -> entry.task.title
        is TopicHistoryEntry.File -> entry.attachment.displayName
    }
    Column {
        TextButton(modifier = Modifier.fillMaxWidth(), enabled = enabled, onClick = onOpen) {
            Column(Modifier.fillMaxWidth()) {
                Text(title)
                Text(
                    stringResource(R.string.topic_history_entry, stringResource(entry.label), date),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (entry is TopicHistoryEntry.File && entry.source != null) {
                    Text(entry.source.title, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (entry is TopicHistoryEntry.Record) {
            TextButton(enabled = enabled, onClick = { onUnlink(entry.task) }) {
                Text(stringResource(R.string.note_link_remove))
            }
        }
    }
}

private val TopicHistoryEntry.rowKey: String
    get() = when (this) {
        is TopicHistoryEntry.Record -> "record-${task.id}"
        is TopicHistoryEntry.File -> "attachment-${attachment.id}"
    }

private val TopicHistoryEntry.label: Int
    get() = when (this) {
        is TopicHistoryEntry.File -> R.string.topic_history_attachment
        is TopicHistoryEntry.Record -> if (task.decisionNote != null) {
            R.string.topic_history_decision
        } else {
            when (task.kind) {
                LifeItemKind.NOTE -> R.string.note_link_note
                LifeItemKind.EVENT -> R.string.topic_history_event
                LifeItemKind.REMINDER -> R.string.topic_history_reminder
                LifeItemKind.HABIT -> R.string.topic_history_habit
                LifeItemKind.TASK -> R.string.note_link_task
            }
        }
    }
