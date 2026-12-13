package com.example.lifeos.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.core.content.ContextCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.lifeos.R
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.sync.SyncConflictPreview
import com.example.lifeos.ui.settings.SettingsUserAction
import java.time.LocalTime


@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    categories: List<Category>,
    hasWebDavPassword: Boolean,
    syncConflictPreview: SyncConflictPreview?,
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
    onAction: (SettingsUserAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var timeTarget by remember { mutableStateOf<SettingsTimeTarget?>(null) }
    var syncPassphraseDialog by remember { mutableStateOf<SyncPassphraseMode?>(null) }
    val syncPassphraseState = rememberTextFieldState()
    var pendingEnableCalendarSync by remember { mutableStateOf(value = false) }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = (grants[Manifest.permission.READ_CALENDAR] == true) &&
            (grants[Manifest.permission.WRITE_CALENDAR] == true)
        if (granted && pendingEnableCalendarSync) {
            onAction(SettingsUserAction.SetCalendarSyncEnabled(true))
        }
        pendingEnableCalendarSync = false
    }

    fun hasCalendarPermission(): Boolean {
        val read = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
        val write = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
        return read && write
    }

    val syncFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        onAction(SettingsUserAction.SetSyncFolderUri(uri?.toString()))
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

    timeTarget?.let { target ->
        key(target) {
            val initialTime = when (target) {
                SettingsTimeTarget.QuietStart -> preferences.quietHoursStart
                SettingsTimeTarget.QuietEnd -> preferences.quietHoursEnd
                SettingsTimeTarget.Digest -> preferences.dailyDigestTime
                SettingsTimeTarget.DefaultNotification -> preferences.defaultNotificationTime
            }
            val timePickerState = rememberTimePickerState(
                initialHour = initialTime.hour,
                initialMinute = initialTime.minute,
            )
            Dialog(onDismissRequest = { timeTarget = null }) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    tonalElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.select_time),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                        )
                        TimePicker(state = timePickerState)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = { timeTarget = null }) {
                                Text(stringResource(R.string.cancel))
                            }
                            TextButton(
                                onClick = {
                                    val selected = LocalTime.of(
                                        timePickerState.hour,
                                        timePickerState.minute,
                                    )
                                    when (target) {
                                        SettingsTimeTarget.DefaultNotification ->
                                            onAction(
                                                SettingsUserAction.SetDefaultNotificationTime(
                                                    selected,
                                                ),
                                            )
                                        SettingsTimeTarget.QuietStart ->
                                            onAction(
                                                SettingsUserAction.SetQuietHoursStart(selected),
                                            )
                                        SettingsTimeTarget.QuietEnd ->
                                            onAction(
                                                SettingsUserAction.SetQuietHoursEnd(selected),
                                            )
                                        SettingsTimeTarget.Digest ->
                                            onAction(
                                                SettingsUserAction.SetDailyDigestTime(selected),
                                            )
                                    }
                                    timeTarget = null
                                },
                            ) {
                                Text(stringResource(R.string.ok))
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsForm(
                preferences = preferences,
                categories = categories,
                context = context,
                hasWebDavPassword = hasWebDavPassword,
                onAction = onAction,
                onPickSyncFolder = { syncFolderLauncher.launch(null) },
                onSyncPassphrase = { syncPassphraseDialog = it },
                onOpenBackup = onOpenBackup,
                onPickTime = { timeTarget = it },
                hasCalendarPermission = { hasCalendarPermission() },
            ) {
                pendingEnableCalendarSync = true
                calendarPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_CALENDAR,
                        Manifest.permission.WRITE_CALENDAR,
                    ),
                )
            }
        }
    }
}
