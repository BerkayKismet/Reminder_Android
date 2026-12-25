package com.example.lifeos.ui.notes

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.lifeos.R
import com.example.lifeos.domain.model.Notebook

@Composable
internal fun CreateNotebookDialog(
    operation: NotebookOperation,
    onClose: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!operation.isBusy) onClose() },
        title = { Text(stringResource(R.string.notebook_create)) },
        text = {
            Column {
                NotebookStatus(operation)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    enabled = !operation.isBusy,
                    label = { Text(stringResource(R.string.notebook_name)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(enabled = !operation.isBusy && title.isNotBlank(), onClick = { onCreate(title) }) {
                Text(stringResource(R.string.notebook_create))
            }
        },
        dismissButton = { NotesCancel(!operation.isBusy, onClose) },
    )
}

@Composable
internal fun DestinationDialog(
    title: String,
    notebooks: List<Notebook>,
    initialId: Long?,
    operation: NotebookOperation,
    onClose: () -> Unit,
    onConfirm: (Long?) -> Unit,
    message: String? = null,
) {
    var selected by rememberSaveable { mutableLongStateOf(initialId ?: UNFILED) }
    val options = listOf(UNFILED to stringResource(R.string.notebook_unfiled)) + notebooks.map { it.id to it.title }
    val valid = options.any { it.first == selected }
    AlertDialog(
        onDismissRequest = { if (!operation.isBusy) onClose() },
        title = { Text(title) },
        text = {
            Column {
                NotebookStatus(operation)
                if (message != null) Text(message)
                NotebookPicker(options, selected, !operation.isBusy) { selected = it }
            }
        },
        confirmButton = {
            Button(enabled = valid && !operation.isBusy, onClick = { onConfirm(selected.takeUnless { it == UNFILED }) }) {
                Text(stringResource(R.string.notebook_confirm))
            }
        },
        dismissButton = { NotesCancel(!operation.isBusy, onClose) },
    )
}

@Composable
internal fun NotebookPicker(
    options: List<Pair<Long, String>>,
    selectedId: Long,
    enabled: Boolean,
    onSelect: (Long) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == selectedId }?.second
    TextButton(enabled = enabled, onClick = { expanded = true }) {
        Text(if (label == null) stringResource(R.string.notebook_pick) else stringResource(R.string.notebook_picker, label))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        options.forEach { (id, title) ->
            DropdownMenuItem(text = { Text(title) }, onClick = {
                expanded = false
                onSelect(id)
            })
        }
    }
}
