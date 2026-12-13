package com.example.lifeos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lifeos.R
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.sync.SyncConflictPreview
import com.example.lifeos.ui.settings.SettingsUserAction

@Composable
internal fun DataSyncSection(
    preferences: UserPreferences,
    hasWebDavPassword: Boolean,
    syncConflictPreview: SyncConflictPreview?,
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    preview.summaryLines.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
                            SyncPassphraseMode.WebDavPassword ->
                                R.string.settings_webdav_password_save
                        },
                    ),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(
                            if (mode == SyncPassphraseMode.WebDavPassword) {
                                R.string.settings_webdav_password
                            } else {
                                R.string.settings_sync_passphrase_message
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedSecureTextField(
                        state = syncPassphraseState,
                        label = {
                            Text(
                                stringResource(
                                    if (mode == SyncPassphraseMode.WebDavPassword) {
                                        R.string.settings_webdav_password
                                    } else {
                                        R.string.backup_passphrase_label
                                    },
                                ),
                            )
                        },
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
                            SyncPassphraseMode.WebDavPassword ->
                                onAction(SettingsUserAction.SaveWebDavPassword(secret))
                        }
                    },
                    enabled = when (mode) {
                        SyncPassphraseMode.WebDavPassword ->
                            syncPassphraseState.text.isNotEmpty()
                        else ->
                            syncPassphraseState.text.length >= BackupFormats.MIN_PASSPHRASE_LENGTH
                    },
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
            Text(stringResource(R.string.settings_sync_opt_in))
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
        Text(
            text = stringResource(R.string.settings_sync_privacy),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.settings_sync_carrier),
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = preferences.syncCarrier == SyncCarrier.SAF,
                onClick = {
                    onAction(SettingsUserAction.SetSyncCarrier(SyncCarrier.SAF))
                },
                label = { Text(stringResource(R.string.settings_sync_carrier_saf)) },
            )
            FilterChip(
                selected = preferences.syncCarrier == SyncCarrier.WEBDAV,
                onClick = {
                    onAction(SettingsUserAction.SetSyncCarrier(SyncCarrier.WEBDAV))
                },
                label = { Text(stringResource(R.string.settings_sync_carrier_webdav)) },
            )
        }
        when (preferences.syncCarrier) {
            SyncCarrier.SAF -> SafSyncSection(
                preferences = preferences,
                onAction = onAction,
                onPickSyncFolder = { syncFolderLauncher.launch(null) },
                onSyncPassphrase = onSyncPassphrase,
            )
            SyncCarrier.WEBDAV -> WebDavSyncSection(
                preferences = preferences,
                hasWebDavPassword = hasWebDavPassword,
                onAction = onAction,
                onSyncPassphrase = onSyncPassphrase,
            )
        }
    }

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
        OutlinedButton(
            onClick = { onAction(SettingsUserAction.SetSyncFolderUri(null)) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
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
private fun WebDavSyncSection(
    preferences: UserPreferences,
    hasWebDavPassword: Boolean,
    onAction: (SettingsUserAction) -> Unit,
    onSyncPassphrase: (SyncPassphraseMode) -> Unit,
) {
    var urlDraft by remember(preferences.webDavUrl) {
        mutableStateOf(preferences.webDavUrl.orEmpty())
    }
    var usernameDraft by remember(preferences.webDavUsername) {
        mutableStateOf(preferences.webDavUsername.orEmpty())
    }
    OutlinedTextField(
        value = urlDraft,
        onValueChange = { urlDraft = it },
        label = { Text(stringResource(R.string.settings_webdav_url)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
    )
    OutlinedButton(
        onClick = {
            onAction(SettingsUserAction.SetWebDavUrl(urlDraft.trim().takeIf { it.isNotEmpty() }))
        },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(stringResource(R.string.save))
    }
    OutlinedTextField(
        value = usernameDraft,
        onValueChange = { usernameDraft = it },
        label = { Text(stringResource(R.string.settings_webdav_username)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedButton(
        onClick = {
            onAction(
                SettingsUserAction.SetWebDavUsername(
                    usernameDraft.trim().takeIf { it.isNotEmpty() },
                ),
            )
        },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(stringResource(R.string.save))
    }
    OutlinedButton(
        onClick = { onSyncPassphrase(SyncPassphraseMode.WebDavPassword) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(stringResource(R.string.settings_webdav_password_save))
    }
    if (hasWebDavPassword) {
        TextButton(
            onClick = { onAction(SettingsUserAction.ClearWebDavPassword) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.settings_webdav_password_clear))
        }
    }
    val webDavReady = !preferences.webDavUrl.isNullOrBlank() &&
        !preferences.webDavUsername.isNullOrBlank() &&
        hasWebDavPassword
    Text(
        text = stringResource(
            if (webDavReady) {
                R.string.settings_webdav_ready
            } else {
                R.string.settings_webdav_not_ready
            },
        ),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (webDavReady) {
        OutlinedButton(
            onClick = { onSyncPassphrase(SyncPassphraseMode.Push) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(stringResource(R.string.settings_sync_push_webdav))
        }
        OutlinedButton(
            onClick = { onSyncPassphrase(SyncPassphraseMode.Pull) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(stringResource(R.string.settings_sync_pull_webdav))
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
            Text(stringResource(R.string.settings_auto_sync_passphrase_cleared))
        }
    }
}

