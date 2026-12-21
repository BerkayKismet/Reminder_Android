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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.lifeos.R
import com.example.lifeos.domain.QuietHoursCalculator
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.ThemeMode
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.ui.settings.SettingsUiState
import com.example.lifeos.ui.settings.SettingsUserAction
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

private val remindBeforeOptions = ReminderOffsets.OPTIONS
private val snoozeOptions = listOf(5, 10, 15, 30)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val quietHoursEndFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

internal enum class SettingsTimeTarget {
    DefaultNotification,
    QuietStart,
    QuietEnd,
    QuietWeekendStart,
    QuietWeekendEnd,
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
    onAction: (SettingsUserAction) -> Unit,
    onOpenBackup: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onPickTime: (SettingsTimeTarget) -> Unit,
    settingsUi: SettingsUiState,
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
            OutlinedButton(
                onClick = onOpenBackup,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(stringResource(R.string.data_management_title))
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
                Text(stringResource(R.string.settings_quiet_hours_weekday))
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
                Text(stringResource(R.string.settings_quiet_hours_weekend))
                TimeSettingField(
                    label = stringResource(R.string.settings_quiet_hours_start),
                    time = preferences.quietHoursWeekendStart,
                    onClick = { onPickTime(SettingsTimeTarget.QuietWeekendStart) },
                )
                TimeSettingField(
                    label = stringResource(R.string.settings_quiet_hours_end),
                    time = preferences.quietHoursWeekendEnd,
                    onClick = { onPickTime(SettingsTimeTarget.QuietWeekendEnd) },
                )
                val now by produceState(System.currentTimeMillis()) {
                    while (true) {
                        value = System.currentTimeMillis()
                        delay(30_000)
                    }
                }
                val zone = ZoneId.systemDefault()
                val release = QuietHoursCalculator.deferIfNeeded(now, preferences, zone)
                if (release > now) {
                    Text(
                        stringResource(
                            R.string.settings_quiet_hours_release,
                            Instant.ofEpochMilli(release).atZone(zone).format(quietHoursEndFormatter),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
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
            TextButton(onClick = { onOpenPlace(SavedPlaceKeys.HOME) }) {
                Text(stringResource(R.string.settings_open_home_place))
            }
            TextButton(onClick = { onOpenPlace(SavedPlaceKeys.WORK) }) {
                Text(stringResource(R.string.settings_open_work_place))
            }

            CalendarSourceSettings(preferences, settingsUi, onAction)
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
