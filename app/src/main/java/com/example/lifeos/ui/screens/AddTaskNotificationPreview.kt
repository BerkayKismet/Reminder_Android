package com.example.lifeos.ui.screens

import android.app.AlarmManager
import android.content.Intent
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.lifeos.R
import com.example.lifeos.domain.NotificationTriggerCalculator
import com.example.lifeos.domain.RepeatOccurrenceCalculator
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.resolveScheduleZone
import com.example.lifeos.notification.canDeliverTaskReminders
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val previewFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE HH:mm", Locale.forLanguageTag("tr-TR"))

@Composable
internal fun AddTaskNotificationPreview(
    state: AddTaskEditorState,
    preferences: UserPreferences,
    includeNewOccurrences: Boolean,
    onPickTime: () -> Unit,
    onPickDate: () -> Unit,
) {
    val date = (if (state.isRepeating) state.seriesStart() else state.taskDate) ?: return
    val context = LocalContext.current
    val alarmManager = remember(context) { context.getSystemService(AlarmManager::class.java) }
    var canNotify by remember(context) { mutableStateOf(canDeliverTaskReminders(context)) }
    var exact by remember(alarmManager) { mutableStateOf(alarmManager?.canScheduleExactAlarms() == true) }
    var deviceZone by remember { mutableStateOf(ZoneId.systemDefault()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canNotify = canDeliverTaskReminders(context)
        exact = alarmManager?.canScheduleExactAlarms() == true
        deviceZone = ZoneId.systemDefault()
    }
    val now by produceState(System.currentTimeMillis(), canNotify, exact, deviceZone) {
        while (true) {
            value = System.currentTimeMillis()
            delay(15_000)
        }
    }

    val dates = if (includeNewOccurrences && state.isRepeating) {
        val end = date.plusMonths(3)
        RepeatOccurrenceCalculator.seriesDates(date, state.repeatType, state.repeatInterval(), state.currentRepeatOptions())
            .takeWhile { it <= end }
    } else {
        sequenceOf(date)
    }
    val preview = NotificationTriggerCalculator.preview(
        dates = dates,
        time = state.notificationTime,
        offsets = state.remindBeforeOffsets,
        nowMillis = now,
        preferences = preferences,
        scheduleZone = resolveScheduleZone(state.scheduleZoneId.takeIf { state.showsScheduleZone() }, deviceZone),
        deviceZone = deviceZone,
    )

    fun format(millis: Long): String = Instant.ofEpochMilli(millis).atZone(deviceZone).format(previewFormatter)

    if (!canNotify) {
        Text(stringResource(R.string.reminder_preview_blocked), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            runCatching { context.startActivity(intent) }
        }) {
            Text(stringResource(R.string.settings_open_notification_settings))
        }
    } else if (!exact && preview.upcoming.isNotEmpty()) {
        Text(stringResource(R.string.reminder_preview_inexact))
        TextButton(onClick = {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData("package:${context.packageName}".toUri())
            runCatching { context.startActivity(intent) }
        }) {
            Text(stringResource(R.string.settings_open_exact_alarm_settings))
        }
    }

    if (canNotify && preview.upcoming.isNotEmpty()) {
        Text(stringResource(R.string.reminder_preview_title), style = MaterialTheme.typography.titleSmall)
        preview.upcoming.forEach { trigger ->
            Text(
                if (trigger.requestedMillis == trigger.deliveryMillis) format(trigger.deliveryMillis)
                else stringResource(
                    R.string.reminder_preview_deferred,
                    format(trigger.requestedMillis),
                    format(trigger.deliveryMillis),
                ),
            )
        }
    }
    if (preview.past.isNotEmpty()) {
        preview.past.forEach { millis ->
            Text(stringResource(R.string.reminder_preview_past, format(millis)), color = MaterialTheme.colorScheme.error)
        }
        TextButton(onClick = onPickTime) { Text(stringResource(R.string.reminder_preview_change_time)) }
        TextButton(onClick = onPickDate) { Text(stringResource(R.string.reminder_preview_change_date)) }
    }
}
