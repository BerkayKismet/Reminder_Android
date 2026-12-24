package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.SharedListChoice
import com.example.lifeos.domain.model.SharedListPackage
import java.time.LocalDate

@Composable
internal fun SharedListPackageDialog(
    preview: SharedListPackagePreview,
    busy: Boolean,
    message: Int?,
    onDismiss: () -> Unit,
    onChoose: (String, SharedListChoice) -> Unit,
    onConfirm: () -> Unit,
) {
    val merge = preview.merge
    val outgoing = preview.export != null
    val changes = merge?.changes.orEmpty()
    val incomingIds = changes.mapTo(mutableSetOf()) { it.incoming.rowId }
    val keptRows = merge?.captured.orEmpty()
        .filter { it.revision.rowId !in incomingIds }
        .mapNotNull { it.revision.row }
    val canConfirm = merge == null || (changes.isNotEmpty() &&
        changes.none { it.isConflict && it.incoming.rowId !in preview.choices })
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(merge?.local?.displayName ?: preview.snapshot.displayName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(when {
                    outgoing -> R.string.shared_list_package_outgoing_hint
                    merge == null -> R.string.shared_list_package_incoming_hint
                    changes.isEmpty() -> R.string.shared_list_merge_current
                    else -> R.string.shared_list_merge_hint
                }))
                if (merge != null) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(changes, key = { it.incoming.rowId }) { change ->
                            val before = change.local?.row
                            val after = change.incoming.row
                            if (change.isConflict) {
                                Column(Modifier.selectableGroup()) {
                                    Text(stringResource(R.string.shared_list_merge_conflict))
                                    SharedListOption(
                                        stringResource(R.string.shared_list_merge_local, rowLabel(before)),
                                        preview.choices[change.incoming.rowId] == SharedListChoice.LOCAL,
                                        busy,
                                    ) { onChoose(change.incoming.rowId, SharedListChoice.LOCAL) }
                                    SharedListOption(
                                        stringResource(R.string.shared_list_merge_incoming, rowLabel(after)),
                                        preview.choices[change.incoming.rowId] == SharedListChoice.INCOMING,
                                        busy,
                                    ) { onChoose(change.incoming.rowId, SharedListChoice.INCOMING) }
                                }
                            } else {
                                val label = when {
                                    before != null && after == null ->
                                        stringResource(R.string.shared_list_merge_delete, rowLabel(before))
                                    before != null && before != after ->
                                        stringResource(R.string.shared_list_merge_edit, rowLabel(before), rowLabel(after))
                                    else -> rowLabel(after)
                                }
                                Text(label)
                            }
                            HorizontalDivider()
                        }
                        if (changes.isNotEmpty() && keptRows.isNotEmpty()) {
                            item { Text(stringResource(R.string.shared_list_merge_kept)) }
                            items(keptRows) { Text(rowLabel(it)) }
                        }
                    }
                } else {
                    val rows = preview.snapshot.rows
                    val deleted = preview.snapshot.revisions.orEmpty().count { it.row == null }
                    if (deleted > 0) Text(stringResource(R.string.shared_list_package_deleted_count, deleted))
                    if (rows.isEmpty() && deleted == 0) {
                        Text(stringResource(R.string.shared_list_package_empty))
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(rows) { row -> Text(rowLabel(row)) }
                    }
                }
                if (message != null) Text(stringResource(message), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            if (merge == null || changes.isNotEmpty()) {
                Button(onClick = onConfirm, enabled = !busy && canConfirm) {
                    Text(stringResource(when {
                        outgoing -> R.string.shared_list_package_save
                        merge != null -> R.string.shared_list_merge_apply
                        else -> R.string.shared_list_package_add
                    }))
                }
            } else {
                TextButton(onClick = onDismiss, enabled = !busy) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        },
        dismissButton = {
            if (merge == null || changes.isNotEmpty()) {
                TextButton(onClick = onDismiss, enabled = !busy) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        },
    )
}

@Composable
private fun SharedListOption(label: String, selected: Boolean, busy: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectable(selected, enabled = !busy, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = !busy)
        Text(label)
    }
}

@Composable
private fun rowLabel(row: SharedListPackage.Row?): String {
    if (row == null) return stringResource(R.string.shared_list_merge_deleted)
    val product = row.shoppingItem?.let { item ->
        listOf(row.title, shoppingAmount(item), item.aisle).filter { it.isNotBlank() }.joinToString(" · ")
    } ?: row.title
    val title = stringResource(
        if (row.isCompleted) R.string.shared_list_package_row_done else R.string.shared_list_package_row_open,
        product,
    )
    val done = row.completion?.by?.let { stringResource(R.string.shared_completion_preview, it) }
    val assignment = row.assignment ?: return listOfNotNull(title, done).joinToString("\n")
    val details = if (assignment.startWeek == null) {
        stringResource(R.string.family_assignment_member, assignment.assigneeOn(LocalDate.now()))
    } else {
        val rotation = stringResource(
            R.string.family_assignment_preview_rotation,
            assignment.startWeek.toString(),
            assignment.members.joinToString(" → "),
        )
        val handoff = assignment.handoff
        if (handoff == null) rotation else rotation + "\n" + stringResource(
            R.string.family_assignment_preview_handoff, handoff.week.toString(), handoff.member,
        )
    }
    return listOfNotNull(title, details, done).joinToString("\n")
}
