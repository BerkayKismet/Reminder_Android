package com.example.lifeos.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.lifeos.R
import com.example.lifeos.domain.PrivateContentRules
import com.example.lifeos.domain.device.DeviceAccess
import com.example.lifeos.domain.device.DeviceReadinessReport
import com.example.lifeos.domain.device.ReconnectTarget
import com.example.lifeos.ui.backup.DeviceCheckUiState
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private const val ALARM_PREVIEW_COUNT = 5

@Composable
fun DeviceCheckSection(
    state: DeviceCheckUiState,
    onOpen: () -> Unit,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
    onVersionedFolderPicked: (Uri) -> Unit,
    onSyncFolderPicked: (Uri) -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Sistem ayarlarından dönünce sonuç güncellenir.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRefresh() }

    if (!state.visible) {
        OutlinedButton(
            onClick = onOpen,
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(stringResource(R.string.device_check_open))
        }
        return
    }

    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.device_check_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.device_check_local), style = MaterialTheme.typography.bodySmall)
            val report = state.report
            if (report == null) {
                if (state.busy) Text(stringResource(R.string.device_check_busy))
            } else {
                DeviceCheckReport(report, onVersionedFolderPicked, onSyncFolderPicked, onOpenAppSettings)
            }
            TextButton(onClick = onRefresh, enabled = !state.busy) {
                Text(stringResource(R.string.device_check_again))
            }
            TextButton(onClick = onClose) { Text(stringResource(R.string.device_check_close)) }
        }
    }
}

@Composable
private fun DeviceCheckReport(
    report: DeviceReadinessReport,
    onVersionedFolderPicked: (Uri) -> Unit,
    onSyncFolderPicked: (Uri) -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val context = LocalContext.current
    val versionedPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(onVersionedFolderPicked)
    }
    val syncPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(onSyncFolderPicked)
    }

    if (report.isComplete) Text(stringResource(R.string.device_check_complete))

    report.missingAccess.forEach { missing ->
        val label = stringResource(
            when (missing.access) {
                DeviceAccess.NOTIFICATIONS -> R.string.device_check_notifications
                DeviceAccess.EXACT_ALARM -> R.string.device_check_exact_alarm
                DeviceAccess.LOCATION -> R.string.device_check_location
                DeviceAccess.BLUETOOTH -> R.string.device_check_bluetooth
                DeviceAccess.CALENDAR -> R.string.device_check_calendar
                DeviceAccess.HEALTH -> R.string.device_check_health
            },
        )
        Text(
            if (missing.recordCount == 0) {
                label
            } else {
                pluralStringResource(
                    R.plurals.device_check_waiting,
                    missing.recordCount,
                    label,
                    missing.recordCount,
                )
            },
        )
        TextButton(onClick = { context.openAccessSettings(missing.access) }) {
            Text(stringResource(R.string.device_check_fix, label))
        }
    }

    if (report.contextRemindersOffCount > 0) {
        Text(
            pluralStringResource(
                R.plurals.device_check_context_off,
                report.contextRemindersOffCount,
                report.contextRemindersOffCount,
            ),
        )
        TextButton(onClick = onOpenAppSettings) { Text(stringResource(R.string.device_check_open_app_settings)) }
    }

    report.reconnect.forEach { target ->
        when (target) {
            ReconnectTarget.VERSIONED_FOLDER -> TextButton(onClick = { versionedPicker.launch(null) }) {
                Text(stringResource(R.string.device_check_versioned_folder))
            }
            ReconnectTarget.SYNC_FOLDER -> TextButton(onClick = { syncPicker.launch(null) }) {
                Text(stringResource(R.string.device_check_sync_folder))
            }
            ReconnectTarget.WEBDAV_PASSWORD -> Text(stringResource(R.string.device_check_webdav))
        }
    }
    Text(stringResource(R.string.device_check_folder_note), style = MaterialTheme.typography.bodySmall)

    val alarmCount = report.alarms.size
    if (alarmCount == 0) {
        Text(stringResource(R.string.device_check_no_alarm))
        return
    }
    Text(
        pluralStringResource(
            if (report.alarmsAllowed) R.plurals.device_check_alarms else R.plurals.device_check_alarms_blocked,
            alarmCount,
            alarmCount,
        ),
        style = MaterialTheme.typography.titleSmall,
    )
    val format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.forLanguageTag("tr-TR"))
    val placeholder = stringResource(R.string.private_notification_title)
    report.alarms.take(ALARM_PREVIEW_COUNT).forEach { alarm ->
        Text(
            stringResource(
                R.string.device_check_alarm_item,
                PrivateContentRules.externalTitle(alarm.task, placeholder),
                format.format(Date(alarm.triggerMillis)),
            ),
        )
    }
    if (alarmCount > ALARM_PREVIEW_COUNT) {
        Text(stringResource(R.string.device_check_more, alarmCount - ALARM_PREVIEW_COUNT))
    }
}

private fun Context.openAccessSettings(access: DeviceAccess) {
    val packageUri = Uri.fromParts("package", packageName, null)
    val intent = when (access) {
        DeviceAccess.NOTIFICATIONS -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        DeviceAccess.EXACT_ALARM -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
        DeviceAccess.HEALTH -> Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
        DeviceAccess.LOCATION, DeviceAccess.BLUETOOTH, DeviceAccess.CALENDAR ->
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
    }
    val _ = runCatching { startActivity(intent) }
}
