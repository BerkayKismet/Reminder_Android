package com.example.lifeos.ui.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.canReceiveNoteSubtasks

internal data class NoteTarget(val kind: NoteLinkKind, val id: Long, val title: String)

internal fun List<NoteLink>.backlinks(
    kind: NoteLinkKind,
    id: Long,
    notes: Map<Long, Task>,
): List<Task> = asSequence()
    .filter { it.kind == kind && it.targetId == id }
    .mapNotNull { notes[it.noteId] }
    .distinctBy(Task::id)
    .toList()

@Composable
internal fun NoteBacklinks(notes: List<Task>, onOpen: (Task) -> Unit) {
    if (notes.isEmpty()) return
    Text(stringResource(R.string.note_link_backlinks), style = MaterialTheme.typography.labelLarge)
    notes.forEach { note ->
        TextButton(onClick = { onOpen(note) }) { Text(note.title) }
    }
}

@Composable
internal fun NoteLinkTools(
    record: Task,
    links: List<NoteLink>,
    targets: List<NoteTarget>,
    tasks: List<Task>,
    viewModel: NoteLinksViewModel,
    onOpen: (NoteTarget) -> Unit,
) {
    val kind = when (record.kind) {
        LifeItemKind.NOTE -> NoteLinkKind.NOTE
        LifeItemKind.TASK -> NoteLinkKind.TASK
        else -> return
    }
    val related = links.filter { (kind == NoteLinkKind.NOTE && it.noteId == record.id) ||
        (it.kind == kind && it.targetId == record.id) }
    var dialog by remember(record.id) { mutableStateOf<NoteLinkDialog?>(null) }
    if (related.isNotEmpty() || kind == NoteLinkKind.NOTE) {
        TextButton(onClick = { dialog = NoteLinkDialog.LINKS }) {
            Text(stringResource(R.string.note_links_count, related.size))
        }
    }
    if (kind == NoteLinkKind.NOTE && record.description.isNotBlank()) {
        TextButton(onClick = { dialog = NoteLinkDialog.CONVERT }) {
            Text(stringResource(R.string.note_link_convert))
        }
    }
    when (dialog) {
        NoteLinkDialog.LINKS -> {
            var busy by remember { mutableStateOf(false) }
            var failed by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { if (!busy) dialog = null },
                title = { Text(stringResource(R.string.note_links_title)) },
                text = {
                    Column {
                        if (failed) WriteError()
                        if (related.isEmpty()) Text(stringResource(R.string.note_links_empty))
                        LazyColumn(Modifier.heightIn(max = 340.dp)) {
                            items(related) { link ->
                                val outgoing = kind == NoteLinkKind.NOTE && link.noteId == record.id
                                val targetKind = if (outgoing) link.kind else NoteLinkKind.NOTE
                                val targetId = if (outgoing) link.targetId else link.noteId
                                val target = targets.find { it.kind == targetKind && it.id == targetId }
                                val subtask = link.subtaskId.takeIf(String::isNotEmpty)?.let { id ->
                                    tasks.find { it.id == link.targetId }?.subtasks?.find { it.id == id }
                                }
                                val available = target != null && (link.subtaskId.isEmpty() || subtask != null)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val label = target?.title ?: stringResource(R.string.note_link_unavailable)
                                    Column(
                                        Modifier.weight(1f).clickable(enabled = available && !busy) {
                                            dialog = null
                                            target?.let(onOpen)
                                        },
                                    ) {
                                        Text(label)
                                        Text(
                                            subtask?.title?.let { stringResource(R.string.note_link_subtask, it) }
                                                ?: stringResource(
                                                    if (available) targetKind.label else R.string.note_link_unavailable,
                                                ),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    TextButton(enabled = !busy, onClick = {
                                        busy = true
                                        failed = false
                                        viewModel.write({ success ->
                                            busy = false
                                            failed = !success
                                        }) {
                                            unlink(link)
                                        }
                                    }) { Text(stringResource(R.string.note_link_remove)) }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    if (kind == NoteLinkKind.NOTE) {
                        TextButton(enabled = !busy, onClick = { dialog = NoteLinkDialog.PICK }) {
                            Text(stringResource(R.string.note_link_add))
                        }
                    }
                },
                dismissButton = {
                    TextButton(enabled = !busy, onClick = { dialog = null }) { Text(stringResource(R.string.ok)) }
                },
            )
        }
        NoteLinkDialog.PICK -> {
            val linkedTargets = related.filter { it.subtaskId.isEmpty() }.map { link ->
                if (link.noteId == record.id) link.kind to link.targetId
                else NoteLinkKind.NOTE to link.noteId
            }.toSet()
            TargetPicker(
                title = stringResource(R.string.note_link_add),
                targets = targets.filter {
                    !(it.kind == NoteLinkKind.NOTE && it.id == record.id) &&
                        (it.kind to it.id) !in linkedTargets
                },
                onDismiss = { dialog = NoteLinkDialog.LINKS },
                onSelect = { target, result ->
                    viewModel.write({ success ->
                        result(success)
                        if (success) dialog = NoteLinkDialog.LINKS
                    }) { link(record.id, target.kind, target.id) }
                },
            )
        }
        NoteLinkDialog.CONVERT -> ConvertNoteLinesDialog(
            note = record,
            parents = tasks.filter { canReceiveNoteSubtasks(record, it) },
            viewModel = viewModel,
            onDismiss = { dialog = null },
            onSuccess = { dialog = NoteLinkDialog.LINKS },
        )
        null -> Unit
    }
}

private enum class NoteLinkDialog { LINKS, PICK, CONVERT }

private val NoteLinkKind.label: Int
    get() = when (this) {
        NoteLinkKind.PERSON -> R.string.note_link_person
        NoteLinkKind.TASK -> R.string.note_link_task
        NoteLinkKind.PROJECT -> R.string.note_link_project
        NoteLinkKind.ASSET -> R.string.note_link_asset
        NoteLinkKind.NOTE -> R.string.note_link_note
    }

@Composable
private fun TargetPicker(
    title: String,
    targets: List<NoteTarget>,
    onDismiss: () -> Unit,
    onSelect: (NoteTarget, (Boolean) -> Unit) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val matches = targets.filter { it.title.contains(query.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.note_link_search)) },
                    enabled = !busy,
                    singleLine = true,
                )
                if (failed) WriteError()
                if (matches.isEmpty()) Text(stringResource(R.string.note_link_no_matches))
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(matches) { target ->
                        TextButton(enabled = !busy, onClick = {
                            busy = true
                            failed = false
                            onSelect(target) { success ->
                                busy = false
                                failed = !success
                            }
                        }) {
                            Text(stringResource(R.string.note_link_target, stringResource(target.kind.label), target.title))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.ok)) }
        },
    )
}

@Composable
private fun ConvertNoteLinesDialog(
    note: Task,
    parents: List<Task>,
    viewModel: NoteLinksViewModel,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
) {
    val lines = remember(note.description) { note.description.lines().withIndex().filter { it.value.isNotBlank() } }
    var selection by remember(note.id, note.description) { mutableStateOf(emptySet<Int>()) }
    var chooseParent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    if (chooseParent) {
        TargetPicker(
            title = stringResource(R.string.note_link_parent),
            targets = parents.map { NoteTarget(NoteLinkKind.TASK, it.id, it.title) },
            onDismiss = { chooseParent = false },
            onSelect = { parent, result ->
                viewModel.convert(note, selection, parent.id) { success ->
                    result(success)
                    if (success) onSuccess()
                }
            },
        )
    } else {
        AlertDialog(
            onDismissRequest = { if (!busy) onDismiss() },
            title = { Text(stringResource(R.string.note_link_convert)) },
            text = {
                Column {
                    if (failed) WriteError()
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(lines, key = { it.index }) { (index, line) ->
                            val checked = index in selection
                            Row(
                                modifier = Modifier.fillMaxWidth().toggleable(
                                    value = checked,
                                    enabled = !busy,
                                    role = Role.Checkbox,
                                    onValueChange = { selection = if (it) selection + index else selection - index },
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Text(line)
                            }
                        }
                    }
                    TextButton(
                        enabled = selection.isNotEmpty() && parents.isNotEmpty() && !busy,
                        onClick = { chooseParent = true },
                    ) { Text(stringResource(R.string.note_link_create_subtasks)) }
                }
            },
            confirmButton = {
                TextButton(enabled = selection.isNotEmpty() && !busy, onClick = {
                    busy = true
                    failed = false
                    viewModel.convert(note, selection, null) { success ->
                        busy = false
                        failed = !success
                        if (success) onSuccess()
                    }
                }) { Text(stringResource(R.string.note_link_create_tasks)) }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun WriteError() {
    Text(stringResource(R.string.note_link_failed), color = MaterialTheme.colorScheme.error)
}
