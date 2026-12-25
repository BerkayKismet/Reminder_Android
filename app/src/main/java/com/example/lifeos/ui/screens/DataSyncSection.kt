package com.example.lifeos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lifeos.R
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.sync.SyncConflictPreview
import com.example.lifeos.domain.sync.SyncConnectionIssue
import com.example.lifeos.domain.sync.SyncConnectionView
import com.example.lifeos.domain.sync.SyncDiffEntry
import com.example.lifeos.domain.sync.SyncDiffKind
import com.example.lifeos.ui.settings.SettingsUserAction
import java.text.DateFormat
import java.util.Date

@Composable
internal fun DataSyncSection(
    preferences: UserPreferences,
    syncConflictPreview: SyncConflictPreview?,
    syncConnection: SyncConnectionView? = null,
    syncConnectionChecking: Boolean = false,
    onAction: (SettingsUserAction) -> Unit,
) {
    var syncPassphraseDialog by remember { mutableStateOf<SyncPassphraseMode?>(null) }
    val syncPassphraseState = rememberTextFieldState()
    val onSyncPassphrase: (SyncPassphraseMode) -> Unit = { syncPassphraseDialog = it }

    val syncFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri?.let { onAction(SettingsUserAction.SetSyncFolderUri(it.toString())) }
    }

    syncConflictPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = { onAction(SettingsUserAction.CancelSyncPullPreview) },
            title = { Text(stringResource(R.string.settings_sync_conflict_preview_title)) },
            text = {
                val scroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(scroll),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    preview.summaryLines.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_sync_diff_preserve_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (preview.hasRecordDiffs) {
                        Text(
                            text = stringResource(R.string.settings_sync_diff_section),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                        )
                        val visibleDiffs = preview.recordDiffs.take(MAX_VISIBLE_SYNC_DIFFS)
                        visibleDiffs.forEach { entry ->
                            Text(
                                text = syncDiffLabel(entry),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        val remaining = preview.recordDiffs.size - visibleDiffs.size
                        if (remaining > 0) {
                            Text(
                                text = stringResource(
                                    R.string.settings_sync_diff_more,
                                    remaining,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onAction(SettingsUserAction.ConfirmSyncPull) }) {
                    Text(stringResource(R.string.settings_sync_conflict_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(SettingsUserAction.CancelSyncPullPreview) }) {
                    Text(stringResource(R.string.settings_sync_conflict_cancel))
                }
            },
        )
    }

    syncPassphraseDialog?.let { mode ->
        AlertDialog(
            onDismissRequest = {
                syncPassphraseDialog = null
                syncPassphraseState.clearText()
            },
            title = {
                Text(
                    stringResource(
                        when (mode) {
                            SyncPassphraseMode.Push -> R.string.settings_sync_push
                            SyncPassphraseMode.Pull -> R.string.settings_sync_pull
                            SyncPassphraseMode.AutoSave ->
                                R.string.settings_auto_sync_passphrase
                        },
                    ),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_sync_passphrase_message),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedSecureTextField(
                        state = syncPassphraseState,
                        label = { Text(stringResource(R.string.backup_passphrase_label)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val secret = syncPassphraseState.text.toString()
                        syncPassphraseState.clearText()
                        syncPassphraseDialog = null
                        when (mode) {
                            SyncPassphraseMode.Push ->
                                onAction(SettingsUserAction.SyncPushEncrypted(secret))
                            SyncPassphraseMode.Pull ->
                                onAction(SettingsUserAction.SyncPullEncrypted(secret))
                            SyncPassphraseMode.AutoSave ->
                                onAction(SettingsUserAction.SaveAutoSyncPassphrase(secret))
                        }
                    },
                    enabled = syncPassphraseState.text.length >= BackupFormats.MIN_PASSPHRASE_LENGTH,
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        syncPassphraseDialog = null
                        syncPassphraseState.clearText()
                    },
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }


    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_sync_enable))
            Text(
                text = stringResource(R.string.settings_sync_opt_in_hint),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = preferences.syncOptInEnabled,
            onCheckedChange = { onAction(SettingsUserAction.SetSyncOptInEnabled(it)) },
        )
    }
    if (preferences.syncOptInEnabled) {
        SyncConnectionStatusSection(
            preferences = preferences,
            connection = syncConnection,
            checking = syncConnectionChecking,
            onRepairSaf = { syncFolderLauncher.launch(null) },
        )
        SafSyncSection(
            preferences = preferences,
            onAction = onAction,
            onPickSyncFolder = { syncFolderLauncher.launch(null) },
            onSyncPassphrase = onSyncPassphrase,
        )
    }

}

@Composable
private fun SyncConnectionStatusSection(
    preferences: UserPreferences,
    connection: SyncConnectionView?,
    checking: Boolean,
    onRepairSaf: () -> Unit,
) {
    Text(
        text = stringResource(R.string.settings_sync_connection_title),
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
    )
    if (checking) {
        Text(
            text = stringResource(R.string.settings_sync_connection_checking),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val issue = connection?.issue ?: SyncConnectionIssue.NOT_CONFIGURED
    val statusText = when (issue) {
        SyncConnectionIssue.NONE -> stringResource(R.string.settings_sync_connection_ok)
        SyncConnectionIssue.NOT_CONFIGURED ->
            stringResource(R.string.settings_sync_connection_not_configured)
        SyncConnectionIssue.SAF_PERMISSION_LOST ->
            stringResource(R.string.settings_sync_connection_saf_lost)
    }
    Text(
        text = statusText,
        fontSize = 12.sp,
        color = if (connection?.isBroken == true) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
    val showTimestamps = connection?.showSeparateTimestamps == true ||
        preferences.lastSyncErrorAtEpochMillis != null
    if (showTimestamps || preferences.lastG1SyncAtEpochMillis != null) {
        Text(
            text = stringResource(
                R.string.settings_sync_last_success,
                formatSyncTimestamp(preferences.lastG1SyncAtEpochMillis)
                    ?: stringResource(R.string.settings_sync_last_missing),
            ),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (connection?.showSeparateTimestamps == true ||
        preferences.lastSyncErrorAtEpochMillis != null
    ) {
        Text(
            text = stringResource(
                R.string.settings_sync_last_error,
                formatSyncTimestamp(preferences.lastSyncErrorAtEpochMillis)
                    ?: stringResource(R.string.settings_sync_last_missing),
            ),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.error,
        )
    }
    if (connection?.issue == SyncConnectionIssue.SAF_PERMISSION_LOST) {
        OutlinedButton(
            onClick = onRepairSaf,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(stringResource(R.string.settings_sync_repair))
        }
    }
}

private fun formatSyncTimestamp(epochMillis: Long?): String? =
    epochMillis?.takeIf { it > 0L }?.let {
        DateFormat.getDateTimeInstance().format(Date(it))
    }

@Composable
private fun SafSyncSection(
    preferences: UserPreferences,
    onAction: (SettingsUserAction) -> Unit,
    onPickSyncFolder: () -> Unit,
    onSyncPassphrase: (SyncPassphraseMode) -> Unit,
) {
    Text(
        text = if (preferences.syncFolderUri.isNullOrBlank()) {
            stringResource(R.string.settings_sync_folder_none)
        } else {
            stringResource(R.string.settings_sync_folder_set)
        },
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedButton(
        onClick = onPickSyncFolder,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(stringResource(R.string.settings_sync_pick_folder))
    }
    if (!preferences.syncFolderUri.isNullOrBlank()) {
        TextButton(
            onClick = { onAction(SettingsUserAction.SetSyncFolderUri(null)) },
        ) {
            Text(stringResource(R.string.settings_sync_clear_folder))
        }
        OutlinedButton(
            onClick = { onSyncPassphrase(SyncPassphraseMode.Push) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(stringResource(R.string.settings_sync_push))
        }
        OutlinedButton(
            onClick = { onSyncPassphrase(SyncPassphraseMode.Pull) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(stringResource(R.string.settings_sync_pull))
        }
        AutoSyncIntervalSection(
            preferences = preferences,
            onAction = onAction,
            onSyncPassphrase = onSyncPassphrase,
        )
    }
}

@Composable
private fun AutoSyncIntervalSection(
    preferences: UserPreferences,
    onAction: (SettingsUserAction) -> Unit,
    onSyncPassphrase: (SyncPassphraseMode) -> Unit,
) {
    Text(
        text = stringResource(R.string.settings_auto_sync_interval),
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
    )
    Text(
        text = stringResource(R.string.settings_auto_sync_hint),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AutoSyncInterval.entries.forEach { interval ->
            FilterChip(
                selected = preferences.autoSyncInterval == interval,
                onClick = {
                    onAction(SettingsUserAction.SetAutoSyncInterval(interval))
                },
                label = {
                    Text(
                        text = when (interval) {
                            AutoSyncInterval.OFF ->
                                stringResource(R.string.settings_auto_sync_off)
                            AutoSyncInterval.EVERY_6_HOURS ->
                                stringResource(R.string.settings_auto_sync_6h)
                            AutoSyncInterval.EVERY_12_HOURS ->
                                stringResource(R.string.settings_auto_sync_12h)
                            AutoSyncInterval.EVERY_24_HOURS ->
                                stringResource(R.string.settings_auto_sync_24h)
                        },
                    )
                },
            )
        }
    }
    if (preferences.autoSyncInterval.isEnabled) {
        OutlinedButton(
            onClick = { onSyncPassphrase(SyncPassphraseMode.AutoSave) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(stringResource(R.string.settings_auto_sync_passphrase))
        }
        TextButton(
            onClick = { onAction(SettingsUserAction.ClearAutoSyncPassphrase) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.settings_auto_sync_passphrase_clear))
        }
    }
}

private const val MAX_VISIBLE_SYNC_DIFFS = 24

@Composable
private fun syncDiffLabel(entry: SyncDiffEntry): String {
    val kindLabel = stringResource(
        when (entry.kind) {
            SyncDiffKind.TASK -> R.string.settings_sync_diff_kind_task
            SyncDiffKind.PERSON -> R.string.settings_sync_diff_kind_person
            SyncDiffKind.CATEGORY -> R.string.settings_sync_diff_kind_category
            SyncDiffKind.SHARED_LIST -> R.string.settings_sync_diff_kind_shared_list
        },
    )
    return when (entry) {
        is SyncDiffEntry.ChangedTitle -> stringResource(
            R.string.settings_sync_diff_changed,
            kindLabel,
            entry.localTitle,
            entry.remoteTitle,
        )
        is SyncDiffEntry.LocalOnly -> stringResource(
            R.string.settings_sync_diff_local_only,
            kindLabel,
            entry.title,
        )
        is SyncDiffEntry.RemoteOnly -> stringResource(
            R.string.settings_sync_diff_remote_only,
            kindLabel,
            entry.title,
        )
    }
}

