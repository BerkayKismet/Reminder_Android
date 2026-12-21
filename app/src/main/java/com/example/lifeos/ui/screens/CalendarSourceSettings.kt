package com.example.lifeos.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.lifeos.R
import com.example.lifeos.domain.calendar.DeviceCalendarInfo
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.ui.settings.SettingsUiState
import com.example.lifeos.ui.settings.SettingsUserAction

@Composable
internal fun CalendarSourceSettings(
    preferences: UserPreferences,
    ui: SettingsUiState,
    onAction: (SettingsUserAction) -> Unit,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val readPermission = Manifest.permission.READ_CALENDAR
    val writePermission = Manifest.permission.WRITE_CALENDAR
    fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    fun needsRationale(permission: String) =
        activity?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, permission) } == true

    // UI status is refreshed on resume. Gateway operations check the live permissions.
    var canRead by remember { mutableStateOf(granted(readPermission)) }
    var canWrite by remember { mutableStateOf(granted(writePermission)) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var rationale by rememberSaveable { mutableStateOf<String?>(null) }
    var showAppSettings by rememberSaveable { mutableStateOf(false) }

    fun refreshGrants() {
        canRead = granted(readPermission)
        canWrite = granted(writePermission)
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        val permission = pending
        pending = null
        refreshGrants()
        showAppSettings = !allowed && permission != null && !needsRationale(permission)
    }
    fun launchPermission(permission: String) {
        pending = permission
        launcher.launch(permission)
    }
    fun requestPermission(permission: String) {
        when {
            granted(permission) -> refreshGrants()
            needsRationale(permission) -> rationale = permission
            else -> launchPermission(permission)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshGrants()
        if (pickerOpen && preferences.calendarSyncEnabled && canRead) {
            onAction(SettingsUserAction.LoadCalendarSources)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_calendar_sync))
            Text(stringResource(R.string.settings_calendar_sync_hint), style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = preferences.calendarSyncEnabled,
            onCheckedChange = { onAction(SettingsUserAction.SetCalendarSyncEnabled(it)) },
        )
    }
    if (!preferences.calendarSyncEnabled) return

    if (canRead) {
        TextButton(onClick = {
            if (granted(readPermission)) {
                onAction(SettingsUserAction.LoadCalendarSources)
                pickerOpen = true
            } else {
                refreshGrants()
            }
        }) { Text(stringResource(R.string.settings_calendar_sources)) }

        if (preferences.calendarId != null && !canWrite) {
            Text(stringResource(R.string.settings_calendar_write_permission_hint))
            TextButton(onClick = { requestPermission(writePermission) }) {
                Text(stringResource(R.string.settings_calendar_grant_write))
            }
        }
        TextButton(
            enabled = !ui.calendarSyncRunning &&
                (preferences.calendarReadIds.isNotEmpty() || (preferences.calendarId != null && canWrite)),
            onClick = { onAction(SettingsUserAction.SyncDeviceCalendarNow) },
        ) { Text(stringResource(R.string.settings_calendar_sync_now)) }
    } else {
        Text(stringResource(R.string.settings_calendar_permission_needed))
        TextButton(onClick = { requestPermission(readPermission) }) {
            Text(stringResource(R.string.settings_calendar_grant_read))
        }
    }

    if (pickerOpen && canRead) {
        CalendarSourcesDialog(
            preferences = preferences,
            calendars = ui.calendarSources,
            loading = ui.calendarLoading,
            onRetry = { onAction(SettingsUserAction.LoadCalendarSources) },
            onDismiss = { pickerOpen = false },
            onSave = { readIds, writeId ->
                onAction(SettingsUserAction.SaveCalendarSources(readIds, writeId))
                pickerOpen = false
            },
        )
    }
    rationale?.let { permission ->
        AlertDialog(
            onDismissRequest = { rationale = null },
            title = { Text(stringResource(R.string.settings_calendar_sync)) },
            text = {
                Text(stringResource(if (permission == readPermission) {
                    R.string.settings_calendar_permission_needed
                } else {
                    R.string.settings_calendar_write_permission_hint
                }))
            },
            confirmButton = {
                TextButton(onClick = {
                    rationale = null
                    launchPermission(permission)
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { rationale = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (showAppSettings) {
        AlertDialog(
            onDismissRequest = { showAppSettings = false },
            title = { Text(stringResource(R.string.settings_calendar_sync)) },
            text = { Text(stringResource(R.string.settings_calendar_open_permission_settings_hint)) },
            confirmButton = {
                TextButton(onClick = {
                    showAppSettings = false
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    })
                }) { Text(stringResource(R.string.settings_calendar_open_permission_settings)) }
            },
            dismissButton = {
                TextButton(onClick = { showAppSettings = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun CalendarSourcesDialog(
    preferences: UserPreferences,
    calendars: List<DeviceCalendarInfo>?,
    loading: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Set<Long>, Long?) -> Unit,
) {
    var readIds by rememberSaveable { mutableStateOf(preferences.calendarReadIds.toLongArray()) }
    var writeId by rememberSaveable { mutableStateOf(preferences.calendarId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_calendar_sources)) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                if (calendars == null) {
                    val message = if (loading) R.string.settings_calendar_loading else R.string.settings_calendar_load_failed
                    Text(stringResource(message))
                    if (!loading) {
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.settings_calendar_retry)) }
                    }
                } else {
                    val writable = calendars.filter { it.isWritable }
                    if (readIds.any { id -> calendars.none { it.id == id } } ||
                        (writeId != null && writable.none { it.id == writeId })
                    ) {
                        Text(stringResource(R.string.settings_calendar_source_unavailable))
                    }
                    Text(stringResource(R.string.settings_calendar_read_sources), style = MaterialTheme.typography.titleSmall)
                    if (calendars.isEmpty()) Text(stringResource(R.string.settings_calendar_no_sources))
                    calendars.forEach { calendar ->
                        val checked = calendar.id in readIds
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(checked, role = Role.Checkbox) { selected ->
                                    readIds = if (selected) readIds + calendar.id
                                    else readIds.filterNot { it == calendar.id }.toLongArray()
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            CalendarSourceLabel(calendar)
                        }
                    }
                    Text(stringResource(R.string.settings_calendar_write_target), style = MaterialTheme.typography.titleSmall)
                    Column(Modifier.selectableGroup()) {
                        CalendarWriteChoice(selected = writeId == null, onClick = { writeId = null }) {
                            Text(stringResource(R.string.settings_calendar_no_write))
                        }
                        writable.forEach { calendar ->
                            CalendarWriteChoice(selected = calendar.id == writeId, onClick = { writeId = calendar.id }) {
                                CalendarSourceLabel(calendar)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = calendars != null,
                onClick = {
                    val available = calendars.orEmpty()
                    onSave(
                        available.map { it.id }.filter { it in readIds }.toSet(),
                        writeId?.takeIf { id -> available.any { it.id == id && it.isWritable } },
                    )
                },
            ) { Text(stringResource(R.string.settings_calendar_save_sources)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun CalendarSourceLabel(calendar: DeviceCalendarInfo) {
    Column {
        Text(calendar.displayName)
        calendar.accountName?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun CalendarWriteChoice(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        label()
    }
}
