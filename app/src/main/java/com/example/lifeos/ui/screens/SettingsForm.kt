package com.example.lifeos.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.lifeos.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.ThemeMode
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.ui.settings.SettingsUserAction
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val remindBeforeOptions = ReminderOffsets.OPTIONS
private val snoozeOptions = listOf(5, 10, 15, 30)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

internal enum class SettingsTimeTarget {
    DefaultNotification,
    QuietStart,
    QuietEnd,
    Digest,
}

internal enum class SyncPassphraseMode {
    Push,
    Pull,
    AutoSave,
    WebDavPassword,
}


@Composable
internal fun SettingsForm(
    preferences: UserPreferences,
    categories: List<Category>,
    context: Context,
    hasWebDavPassword: Boolean,
    onAction: (SettingsUserAction) -> Unit,
    onPickSyncFolder: () -> Unit,
    onSyncPassphrase: (SyncPassphraseMode) -> Unit,
    onOpenBackup: () -> Unit,
    onPickTime: (SettingsTimeTarget) -> Unit,
    hasCalendarPermission: () -> Boolean,
    onRequestCalendarPermission: () -> Unit,
) {
            Text(
                text = stringResource(R.string.settings_calm_today_section),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            Text(
                text = stringResource(R.string.settings_calm_today_section_hint),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_simple_mode))
                    Text(
                        text = stringResource(R.string.settings_simple_mode_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.simpleMode,
                    onCheckedChange = { onAction(SettingsUserAction.SetSimpleMode(it)) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_today_urgent_only))
                    Text(
                        text = stringResource(R.string.settings_today_urgent_only_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.todayUrgentOnly,
                    onCheckedChange = { onAction(SettingsUserAction.SetTodayUrgentOnly(it)) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_advanced_life_tools))
                    Text(
                        text = stringResource(R.string.settings_advanced_life_tools_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.advancedLifeToolsEnabled,
                    onCheckedChange = {
                        onAction(SettingsUserAction.SetAdvancedLifeToolsEnabled(it))
                    },
                )
            }
            TextButton(onClick = { onAction(SettingsUserAction.SetOnboardingCompleted(completed = false)) }) {
                Text(stringResource(R.string.settings_replay_onboarding))
            }

            Text(
                text = stringResource(R.string.settings_security),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_app_lock))
                    Text(
                        text = stringResource(R.string.settings_app_lock_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.appLockEnabled,
                    onCheckedChange = { onAction(SettingsUserAction.SetAppLockEnabled(it)) },
                )
            }

            Text(
                text = stringResource(R.string.settings_continuity),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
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
                        onPickSyncFolder = onPickSyncFolder,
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
            OutlinedButton(
                onClick = onOpenBackup,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(stringResource(R.string.settings_open_encrypted_backup))
            }

            Text(
                text = stringResource(R.string.settings_medication_title),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            Text(
                text = stringResource(R.string.medication_disclaimer),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = stringResource(R.string.settings_theme),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = preferences.themeMode == mode,
                        onClick = { onAction(SettingsUserAction.SetThemeMode(mode)) },
                        label = {
                            Text(
                                text = when (mode) {
                                    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                                    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                                    ThemeMode.DARK -> stringResource(R.string.theme_dark)
                                },
                            )
                        },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_dynamic_color))
                    Text(
                        text = stringResource(R.string.settings_dynamic_color_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.useDynamicColor,
                    onCheckedChange = { onAction(SettingsUserAction.SetUseDynamicColor(it)) },
                )
            }

            Text(
                text = stringResource(R.string.settings_notifications),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            TextButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    runCatching { context.startActivity(intent) }
                },
            ) {
                Text(stringResource(R.string.settings_open_notification_settings))
            }
            TextButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = "package:${context.packageName}".toUri()
                    }
                    runCatching { context.startActivity(intent) }
                },
            ) {
                Text(stringResource(R.string.settings_open_exact_alarm_settings))
            }
            TextButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    runCatching { context.startActivity(intent) }
                },
            ) {
                Text(stringResource(R.string.settings_open_battery_settings))
            }

            Text(
                text = stringResource(R.string.settings_snooze_duration),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                snoozeOptions.forEach { minutes ->
                    FilterChip(
                        selected = preferences.snoozeMinutes == minutes,
                        onClick = { onAction(SettingsUserAction.SetSnoozeMinutes(minutes)) },
                        label = {
                            Text(stringResource(R.string.settings_snooze_minutes, minutes))
                        },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_quiet_hours))
                    Text(
                        text = stringResource(R.string.settings_quiet_hours_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.quietHoursEnabled,
                    onCheckedChange = { onAction(SettingsUserAction.SetQuietHoursEnabled(it)) },
                )
            }
            if (preferences.quietHoursEnabled) {
                TimeSettingField(
                    label = stringResource(R.string.settings_quiet_hours_start),
                    time = preferences.quietHoursStart,
                    onClick = { onPickTime(SettingsTimeTarget.QuietStart) },
                )
                TimeSettingField(
                    label = stringResource(R.string.settings_quiet_hours_end),
                    time = preferences.quietHoursEnd,
                    onClick = { onPickTime(SettingsTimeTarget.QuietEnd) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_daily_digest))
                    Text(
                        text = stringResource(R.string.settings_daily_digest_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.dailyDigestEnabled,
                    onCheckedChange = { onAction(SettingsUserAction.SetDailyDigestEnabled(it)) },
                )
            }
            if (preferences.dailyDigestEnabled) {
                TimeSettingField(
                    label = stringResource(R.string.settings_daily_digest_time),
                    time = preferences.dailyDigestTime,
                    onClick = { onPickTime(SettingsTimeTarget.Digest) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_location_reminders))
                    Text(
                        text = stringResource(R.string.settings_location_reminders_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.locationRemindersEnabled,
                    onCheckedChange = {
                        onAction(SettingsUserAction.SetLocationRemindersEnabled(it))
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_away_mode))
                    Text(
                        text = stringResource(R.string.settings_away_mode_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.awayModeEnabled,
                    onCheckedChange = {
                        onAction(SettingsUserAction.SetAwayModeEnabled(it))
                    },
                )
            }
            Text(
                text = stringResource(R.string.settings_location_permission_needed),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { onAction(SettingsUserAction.SaveHomeLocation()) }) {
                Text(stringResource(R.string.settings_save_home_location))
            }
            if ((preferences.homeLatitude != null) && (preferences.homeLongitude != null)) {
                TextButton(onClick = { onAction(SettingsUserAction.ClearHomeLocation) }) {
                    Text(stringResource(R.string.settings_clear_home_location))
                }
            }
            TextButton(onClick = { onAction(SettingsUserAction.SaveWorkLocation()) }) {
                Text(stringResource(R.string.settings_save_work_location))
            }
            if ((preferences.workLatitude != null) && (preferences.workLongitude != null)) {
                TextButton(onClick = { onAction(SettingsUserAction.ClearWorkLocation) }) {
                    Text(stringResource(R.string.settings_clear_work_location))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_calendar_sync))
                    Text(
                        text = stringResource(R.string.settings_calendar_sync_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.calendarSyncEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            onAction(SettingsUserAction.SetCalendarSyncEnabled(enabled = false))
                            return@Switch
                        }
                        if (hasCalendarPermission()) {
                            onAction(SettingsUserAction.SetCalendarSyncEnabled(enabled = true))
                        } else {
                            onRequestCalendarPermission()
                        }
                    },
                )
            }
            if (preferences.calendarSyncEnabled) {
                Text(
                    text = stringResource(R.string.settings_calendar_conflict_policy),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = preferences.calendarConflictPolicy ==
                            CalendarConflictPolicy.LAST_WRITE,
                        onClick = {
                            onAction(
                                SettingsUserAction.SetCalendarConflictPolicy(
                                    CalendarConflictPolicy.LAST_WRITE,
                                ),
                            )
                        },
                        label = {
                            Text(stringResource(R.string.settings_calendar_conflict_last_write))
                        },
                    )
                    FilterChip(
                        selected = preferences.calendarConflictPolicy ==
                            CalendarConflictPolicy.CALENDAR_PRIMARY,
                        onClick = {
                            onAction(
                                SettingsUserAction.SetCalendarConflictPolicy(
                                    CalendarConflictPolicy.CALENDAR_PRIMARY,
                                ),
                            )
                        },
                        label = {
                            Text(
                                stringResource(R.string.settings_calendar_conflict_calendar_primary),
                            )
                        },
                    )
                }
                TextButton(onClick = { onAction(SettingsUserAction.SyncDeviceCalendarNow) }) {
                    Text(stringResource(R.string.settings_calendar_sync_now))
                }
            } else {
                Text(
                    text = stringResource(R.string.settings_calendar_permission_needed),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_health_connect))
                    Text(
                        text = stringResource(R.string.settings_health_connect_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.healthConnectEnabled,
                    onCheckedChange = {
                        onAction(SettingsUserAction.SetHealthConnectEnabled(it))
                    },
                )
            }

            Text(
                text = stringResource(R.string.settings_defaults),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )

            TimeSettingField(
                label = stringResource(R.string.default_notification_time),
                time = preferences.defaultNotificationTime,
                onClick = { onPickTime(SettingsTimeTarget.DefaultNotification) },
            )

            Text(
                text = stringResource(R.string.remind_before_label),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                remindBeforeOptions.forEach { minutes ->
                    FilterChip(
                        selected = preferences.defaultRemindBeforeMinutes == minutes,
                        onClick = {
                            onAction(SettingsUserAction.SetDefaultRemindBeforeMinutes(minutes))
                        },
                        label = {
                            Text(
                                text = if (minutes == 0) {
                                    stringResource(R.string.remind_at_time)
                                } else {
                                    stringResource(R.string.remind_minutes_before, minutes)
                                },
                            )
                        },
                    )
                }
            }

            Text(
                text = stringResource(R.string.default_category),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = preferences.defaultCategoryId == null,
                    onClick = { onAction(SettingsUserAction.SetDefaultCategoryId(null)) },
                    label = { Text(stringResource(R.string.default_category_none)) },
                )
                categories.forEach { (id, name) ->
                    FilterChip(
                        selected = preferences.defaultCategoryId == id,
                        onClick = { onAction(SettingsUserAction.SetDefaultCategoryId(id)) },
                        label = { Text(name) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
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

@Composable
private fun TimeSettingField(
    label: String,
    time: LocalTime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = time.format(timeFormatter),
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = stringResource(R.string.select_time),
            )
        },
    )
}
