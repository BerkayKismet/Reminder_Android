package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.RecordText
import com.example.lifeos.domain.model.TextRevision
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun TextHistoryButton(
    saved: RecordText,
    revisions: List<TextRevision>,
    canApply: Boolean,
    onApply: (RecordText) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = true }) {
        Text(stringResource(R.string.text_history))
    }
    if (!open) return

    var index by rememberSaveable { mutableIntStateOf(0) }
    val selectedIndex = index.coerceIn(0, revisions.lastIndex.coerceAtLeast(0))
    val revision = revisions.getOrNull(selectedIndex)
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.text_history)) },
        text = {
            if (revision == null) {
                Text(stringResource(R.string.text_history_empty))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val replaced = Instant.ofEpochMilli(revision.replacedAt).atZone(ZoneId.systemDefault())
                    val date = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).format(replaced)
                    Text(stringResource(R.string.text_history_position, selectedIndex + 1, revisions.size, date))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(enabled = selectedIndex > 0, onClick = { index = selectedIndex - 1 }) {
                            Text(stringResource(R.string.text_history_newer))
                        }
                        TextButton(enabled = selectedIndex < revisions.lastIndex, onClick = { index = selectedIndex + 1 }) {
                            Text(stringResource(R.string.text_history_older))
                        }
                    }
                    key(selectedIndex) {
                        SelectionContainer {
                            Column(
                                modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HistoryText(stringResource(R.string.text_history_saved), saved)
                                HistoryText(stringResource(R.string.text_history_previous), revision.text)
                            }
                        }
                    }
                    Text(stringResource(if (canApply) R.string.text_history_apply_hint else R.string.text_history_dirty))
                }
            }
        },
        confirmButton = {
            if (revision != null) {
                TextButton(
                    enabled = canApply && revision.text != saved,
                    onClick = {
                        onApply(revision.text)
                        open = false
                    },
                ) { Text(stringResource(R.string.text_history_apply)) }
            }
        },
        dismissButton = {
            TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun HistoryText(label: String, text: RecordText) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        text.title?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
        Text(text.body.ifEmpty { stringResource(R.string.text_history_blank_body) })
    }
}
