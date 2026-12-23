package com.example.lifeos.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.NotesMarkdownSelection
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

@Composable
internal fun MarkdownExportDialog(
    notes: List<Task>,
    operation: NotebookOperation,
    onExport: (NotesMarkdownSelection) -> Unit,
    onClose: () -> Unit,
) {
    var ids by rememberSaveable { mutableStateOf(longArrayOf()) }
    var includeJournal by rememberSaveable { mutableStateOf(false) }
    var startText by rememberSaveable { mutableStateOf("") }
    var endText by rememberSaveable { mutableStateOf("") }
    val start = runCatching { LocalDate.parse(startText.trim()) }.getOrNull()
    val end = runCatching { LocalDate.parse(endText.trim()) }.getOrNull()
    val range = if (includeJournal && start != null && end != null && start <= end) start..end else null
    val chosenIds = ids.toSet()
    val selected = notes.asSequence().map { it.id }.filter { it in chosenIds }.toSet()
    val busy = operation.isBusy

    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text(stringResource(R.string.notes_export_title)) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    NotebookStatus(operation)
                    Text(stringResource(R.string.notes_export_explanation))
                    NotesCheckbox(stringResource(R.string.notes_export_include_journal), includeJournal, !busy) {
                        includeJournal = it
                    }
                    if (includeJournal) {
                        ExportDateField(startText, R.string.notes_export_start, !busy) { startText = it }
                        ExportDateField(endText, R.string.notes_export_end, !busy) { endText = it }
                        if (range == null) Text(stringResource(R.string.notes_export_valid_range))
                    }
                }
                items(notes, key = { it.id }) { note ->
                    val label = if (note.isPrivate) {
                        stringResource(R.string.notes_export_private_note, note.title)
                    } else note.title
                    NotesCheckbox(label, note.id in selected, !busy) { checked ->
                        ids = if (checked) ids + note.id else ids.filterNot { it == note.id }.toLongArray()
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && (!includeJournal || range != null) && (selected.isNotEmpty() || range != null),
                onClick = { onExport(NotesMarkdownSelection(selected, range)) },
            ) { Text(stringResource(R.string.notes_export_save)) }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onClose) { Text(stringResource(R.string.notes_close)) }
        },
    )
}

@Composable
private fun ExportDateField(value: String, label: Int, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun NotesCheckbox(text: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange),
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Text(text)
    }
}

@Composable
internal fun NotesCancel(enabled: Boolean, onClose: () -> Unit) {
    TextButton(enabled = enabled, onClick = onClose) { Text(stringResource(R.string.cancel)) }
}

@Composable
internal fun NotebookStatus(operation: NotebookOperation) {
    val message = when (operation) {
        NotebookOperation.BUSY -> R.string.notebook_working
        NotebookOperation.FAILED -> R.string.notebook_failed
        NotebookOperation.EXPORTED -> R.string.notes_export_success
        NotebookOperation.EMPTY_EXPORT -> R.string.notes_export_empty
        else -> return
    }
    Text(stringResource(message))
}

internal val NotebookOperation.isBusy: Boolean
    get() = this == NotebookOperation.BUSY || this == NotebookOperation.PICK_DOCUMENT ||
        this == NotebookOperation.AWAITING_DOCUMENT
