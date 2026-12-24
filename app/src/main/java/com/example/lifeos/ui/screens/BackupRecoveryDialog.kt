package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.lifeos.R
import com.example.lifeos.domain.SearchTextRules
import com.example.lifeos.domain.backup.RecoverableRecord
import com.example.lifeos.domain.backup.RecoveryConflictPolicy
import com.example.lifeos.domain.backup.RecoveryPreview
import com.example.lifeos.domain.backup.RecoveryRecordKind
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.ui.backup.BackupRecoveryUiState
import com.example.lifeos.ui.backup.BackupUserAction
import java.time.format.DateTimeFormatter
import java.util.Locale

private val recordDateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("tr-TR"))

@Composable
internal fun BackupRecoveryDialog(
    state: BackupRecoveryUiState,
    busy: Boolean,
    onAction: (BackupUserAction) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val preview = state.preview
    val showsPrivate = preview?.conflicts?.any { it.isPrivate } ?: state.records.any { it.isPrivate }
    val canConfirm = preview == null || preview.outcome(state.policy).recordCount > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            securePolicy = if (showsPrivate) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
        ),
        title = {
            Text(
                stringResource(
                    if (preview == null) R.string.backup_recovery_select_title
                    else R.string.backup_recovery_review_title,
                ),
            )
        },
        text = {
            if (preview == null) {
                RecordSelection(state, query, busy, onQueryChange = { query = it }, onAction = onAction)
            } else {
                RecoveryReview(state, preview, busy, onAction)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && state.selected.isNotEmpty() && canConfirm,
                onClick = {
                    onAction(
                        if (preview == null) BackupUserAction.ReviewRecordRecovery
                        else BackupUserAction.ConfirmRecordRecovery,
                    )
                },
            ) {
                Text(
                    if (preview == null) stringResource(R.string.backup_recovery_continue, state.selected.size)
                    else stringResource(R.string.backup_recovery_confirm),
                )
            }
        },
        dismissButton = {
            if (preview != null) {
                TextButton(enabled = !busy, onClick = { onAction(BackupUserAction.EditRecoverySelection) }) {
                    Text(stringResource(R.string.backup_recovery_back))
                }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun RecordSelection(
    state: BackupRecoveryUiState,
    query: String,
    busy: Boolean,
    onQueryChange: (String) -> Unit,
    onAction: (BackupUserAction) -> Unit,
) {
    val visible = remember(state.records, query) {
        val needle = SearchTextRules.fold(query.trim())
        state.records.filter { needle.isEmpty() || needle in SearchTextRules.fold(it.title) }
    }
    LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
        item {
            Text(stringResource(R.string.backup_recovery_select_message))
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.backup_recovery_search)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
        }
        if (visible.isEmpty()) {
            item { Text(stringResource(R.string.backup_recovery_empty)) }
        }
        items(visible, key = { "${it.key.kind}-${it.key.id}" }) { record ->
            val checked = record.key in state.selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = checked, enabled = !busy, role = Role.Checkbox) {
                        onAction(BackupUserAction.ToggleRecoveryRecord(record.key))
                    }
                    .padding(vertical = 4.dp),
            ) {
                Checkbox(checked = checked, onCheckedChange = null, enabled = !busy)
                Column(modifier = Modifier.weight(1f)) {
                    Text(record.title, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        listOfNotNull(
                            stringResource(record.kindLabel()),
                            record.date?.format(recordDateFormat),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecoveryReview(
    state: BackupRecoveryUiState,
    preview: RecoveryPreview,
    busy: Boolean,
    onAction: (BackupUserAction) -> Unit,
) {
    val outcome = preview.outcome(state.policy)
    LazyColumn(
        modifier = Modifier.heightIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.previewChanged) {
            item {
                Text(
                    stringResource(R.string.backup_recovery_changed),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        item {
            Text(
                stringResource(R.string.backup_recovery_outcome, outcome.recordCount, outcome.attachmentCount),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        if (outcome.recordCount == 0) {
            item { Text(stringResource(R.string.backup_recovery_nothing)) }
        }
        if (outcome.missingAttachmentCount > 0) {
            item {
                Text(
                    stringResource(R.string.backup_recovery_missing_attachments, outcome.missingAttachmentCount),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        if (preview.conflicts.isNotEmpty()) {
            items(RecoveryConflictPolicy.entries) { policy ->
                val selected = state.policy == policy
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(selected = selected, enabled = !busy, role = Role.RadioButton) {
                            onAction(BackupUserAction.SetRecoveryPolicy(policy))
                        },
                ) {
                    RadioButton(selected = selected, onClick = null, enabled = !busy)
                    Text(
                        stringResource(
                            when (policy) {
                                RecoveryConflictPolicy.CREATE_COPY -> R.string.backup_recovery_policy_copy
                                RecoveryConflictPolicy.KEEP_EXISTING -> R.string.backup_recovery_policy_keep
                            },
                        ),
                    )
                }
            }
            item {
                Text(
                    stringResource(R.string.backup_recovery_conflicts, preview.conflicts.size),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            items(preview.conflicts) { conflict ->
                Text(
                    stringResource(
                        if (conflict.existingInTrash) R.string.backup_recovery_conflict_trashed
                        else R.string.backup_recovery_conflict_item,
                        conflict.backupTitle,
                        conflict.existingTitle,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        item {
            Text(
                stringResource(R.string.backup_recovery_links_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun RecoverableRecord.kindLabel(): Int = when (key.kind) {
    RecoveryRecordKind.PROJECT -> R.string.backup_recovery_kind_project
    RecoveryRecordKind.PERSON -> R.string.backup_recovery_kind_person
    RecoveryRecordKind.ASSET -> R.string.backup_recovery_kind_asset
    RecoveryRecordKind.ITEM -> when (itemKind) {
        LifeItemKind.HABIT -> R.string.kind_habit
        LifeItemKind.EVENT -> R.string.kind_event
        LifeItemKind.NOTE -> R.string.kind_note
        LifeItemKind.REMINDER -> R.string.kind_reminder
        LifeItemKind.TASK, null -> R.string.kind_task
    }
}
