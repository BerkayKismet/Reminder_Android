package com.example.lifeos.ui.notes

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.R
import com.example.lifeos.domain.model.Task

private const val ALL = -1L
internal const val UNFILED = 0L

@Composable
internal fun NotebookDialogs(
    viewModel: NotebookViewModel,
    notebooksOpen: Boolean,
    exportOpen: Boolean,
    onCloseNotebooks: () -> Unit,
    onCloseExport: () -> Unit,
    onOpenExport: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (Task) -> Unit,
    onArchiveNote: (Task) -> Unit,
) {
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) {
        viewModel.onDocumentResult(it?.toString())
    }
    LaunchedEffect(operation) {
        if (operation == NotebookOperation.PICK_DOCUMENT) {
            viewModel.onDocumentPickerOpened()
            try {
                picker.launch("lifeos-notlar-gunluk.md")
            } catch (_: ActivityNotFoundException) {
                viewModel.onDocumentPickerFailed()
            }
        }
    }
    if (!notebooksOpen && !exportOpen) return
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (exportOpen) {
        MarkdownExportDialog(state.notes, operation, viewModel::prepareExport) {
            viewModel.clearStatus()
            onCloseExport()
        }
    } else {
        NotebookManagerDialog(state, operation, viewModel, onOpenExport, onAddNote, onEditNote, onArchiveNote) {
            viewModel.clearStatus()
            onCloseNotebooks()
        }
    }
}

@Composable
private fun NotebookManagerDialog(
    state: NotebooksUiState,
    operation: NotebookOperation,
    viewModel: NotebookViewModel,
    onExport: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Task) -> Unit,
    onArchive: (Task) -> Unit,
    onClose: () -> Unit,
) {
    var filter by rememberSaveable { mutableLongStateOf(ALL) }
    var archived by rememberSaveable { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var moveId by rememberSaveable { mutableStateOf<Long?>(null) }
    var removeId by rememberSaveable { mutableStateOf<Long?>(null) }
    val notebook = state.notebooks.firstOrNull { it.id == filter }
    val activeFilter = if (filter > UNFILED && notebook == null) ALL else filter
    val noteToMove = state.notes.firstOrNull { it.id == moveId }
    val notebookToRemove = state.notebooks.firstOrNull { it.id == removeId }
    val busy = operation.isBusy
    when {
        creating -> CreateNotebookDialog(operation, { creating = false }) { title ->
            viewModel.create(title) { creating = false }
        }
        noteToMove != null -> DestinationDialog(
            title = stringResource(R.string.notebook_move_note, noteToMove.title),
            notebooks = state.notebooks,
            initialId = noteToMove.notebookId,
            operation = operation,
            onClose = { moveId = null },
            onConfirm = { target -> viewModel.move(noteToMove.id, target) { moveId = null } },
        )
        notebookToRemove != null -> DestinationDialog(
            title = stringResource(R.string.notebook_remove, notebookToRemove.title),
            notebooks = state.notebooks.filter { it.id != notebookToRemove.id },
            initialId = null,
            operation = operation,
            message = stringResource(R.string.notebook_remove_message),
            onClose = { removeId = null },
            onConfirm = { target ->
                viewModel.remove(notebookToRemove.id, target) {
                    filter = target ?: UNFILED
                    removeId = null
                }
            },
        )
        else -> {
            val notes = state.notes.filter {
                it.isArchived == archived && (activeFilter == ALL || (it.notebookId ?: UNFILED) == activeFilter)
            }
            val options = listOf(
                ALL to stringResource(R.string.notebooks_all),
                UNFILED to stringResource(R.string.notebook_unfiled),
            ) + state.notebooks.map { it.id to it.title }
            AlertDialog(
                onDismissRequest = { if (!busy) onClose() },
                title = { Text(stringResource(R.string.notebooks_title)) },
                text = {
                    LazyColumn(Modifier.heightIn(max = 460.dp)) {
                        item {
                            NotebookStatus(operation)
                            NotebookPicker(options, activeFilter, !busy) { filter = it }
                            TextButton(enabled = !busy, onClick = { creating = true }) {
                                Text(stringResource(R.string.notebook_create))
                            }
                            if (notebook != null) {
                                TextButton(enabled = !busy, onClick = { removeId = notebook.id }) {
                                    Text(stringResource(R.string.notebook_remove, notebook.title))
                                }
                            }
                            NotesCheckbox(stringResource(R.string.notebooks_show_archive), archived, !busy) {
                                archived = it
                            }
                        }
                        if (notes.isEmpty()) item { Text(stringResource(R.string.notebooks_empty)) }
                        items(notes, key = { it.id }) { note ->
                            NoteActionsRow(
                                note = note,
                                enabled = !busy,
                                onEdit = { onEdit(note) },
                                onMove = { moveId = note.id },
                                onPin = { viewModel.pin(note.id, !note.isNotePinned) },
                                onArchive = { onArchive(note) },
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        viewModel.clearStatus()
                        onExport()
                    }) { Text(stringResource(R.string.notes_export_title)) }
                },
                dismissButton = {
                    TextButton(enabled = !busy, onClick = onAdd) { Text(stringResource(R.string.notebook_add_note)) }
                },
            )
        }
    }
}

@Composable
private fun NoteActionsRow(
    note: Task,
    enabled: Boolean,
    onEdit: () -> Unit,
    onMove: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ListItem(
        supportingContent = { if (note.isNotePinned) Text(stringResource(R.string.notebook_pinned)) },
        modifier = Modifier.clickable(enabled = enabled, onClick = onEdit),
        trailingContent = {
            TextButton(enabled = enabled, onClick = { expanded = true }) {
                Text(stringResource(R.string.notebook_note_actions))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                val pinLabel = if (note.isNotePinned) R.string.notebook_unpin else R.string.notebook_pin
                val archiveLabel = if (note.isArchived) R.string.notebook_unarchive else R.string.notebook_archive
                listOf(R.string.notebook_move to onMove, pinLabel to onPin, archiveLabel to onArchive).forEach { (label, action) ->
                    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                        expanded = false
                        action()
                    })
                }
            }
        },
    ) { Text(note.title) }
}
