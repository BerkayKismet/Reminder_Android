package com.example.lifeos.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.R
import com.example.lifeos.domain.NotificationTriggerCalculator
import com.example.lifeos.domain.model.TaskReminderReason
import com.example.lifeos.domain.model.TaskReminderState
import com.example.lifeos.notification.AlarmScheduleResult
import com.example.lifeos.ui.TaskUserAction
import com.example.lifeos.ui.TaskViewModel
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskReminderDialog(viewModel: TaskViewModel) {
    val taskId by viewModel.reminderTaskId.collectAsStateWithLifecycle()
    val id = taskId ?: return
    val status by viewModel.reminderStatus.collectAsStateWithLifecycle()
    val error by viewModel.reminderError.collectAsStateWithLifecycle()
    val saving by viewModel.reminderSaving.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val initial = remember(id) { ZonedDateTime.now(zone).plusHours(1) }
    var dateMillis by rememberSaveable(id) {
        mutableStateOf(initial.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    }
    var step by rememberSaveable(id) { mutableStateOf(0) }
    var timeMinutes by rememberSaveable(id) { mutableStateOf(initial.hour * 60 + initial.minute) }
    val close: () -> Unit = { if (!saving) viewModel.onAction(TaskUserAction.CloseReminder) }

    when (step) {
        1 -> {
            val date = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
            DatePickerDialog(
                onDismissRequest = { step = 0 },
                confirmButton = {
                    TextButton(enabled = date.selectedDateMillis != null, onClick = {
                        dateMillis = date.selectedDateMillis ?: return@TextButton
                        step = 2
                    }) { Text(stringResource(R.string.ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { step = 0 }) { Text(stringResource(R.string.cancel)) }
                },
            ) { DatePicker(state = date) }
        }
        2 -> {
            val time = rememberTimePickerState(timeMinutes / 60, timeMinutes % 60, is24Hour = true)
            TimePickerDialog(
                onCancel = { step = 1 },
                onConfirm = {
                    timeMinutes = time.hour * 60 + time.minute
                    val date = Instant.ofEpochMilli(dateMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    val millis = NotificationTriggerCalculator.toEpochMilli(
                        date, LocalTime.of(time.hour, time.minute), remindBeforeMinutes = 0, zoneId = zone,
                    )
                    step = 0
                    viewModel.onAction(TaskUserAction.SetReminder(millis))
                },
            ) { TimePicker(state = time) }
        }
        else -> AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.reminder_history)) },
            text = {
                Column {
                    val entry = status?.takeIf { it.first == id }?.second
                    if (entry == null) {
                        Text(stringResource(R.string.reminder_history_empty))
                    } else {
                        val label = when (entry.state) {
                            TaskReminderState.PLANNED -> R.string.reminder_planned
                            TaskReminderState.DISPLAY_REQUESTED -> R.string.reminder_requested
                            TaskReminderState.SNOOZED -> R.string.reminder_snoozed
                            TaskReminderState.SKIPPED -> R.string.reminder_skipped
                        }
                        val format = remember {
                            DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR"))
                        }
                        Text(stringResource(label, format.format(Instant.ofEpochMilli(entry.timeMillis).atZone(zone))))
                        val reason = when (entry.reason) {
                            TaskReminderReason.PAST_TIME -> R.string.reminder_past
                            TaskReminderReason.NOTIFICATIONS_DISABLED -> R.string.reminder_blocked
                            TaskReminderReason.QUIET_HOURS -> R.string.reminder_quiet
                            TaskReminderReason.TASK_INACTIVE -> R.string.reminder_inactive
                            null -> null
                        }
                        if (reason != null) Text(stringResource(reason))
                    }
                    when (error) {
                        AlarmScheduleResult.SkippedPastTime -> Text(stringResource(R.string.reminder_past))
                        AlarmScheduleResult.Skipped -> Text(stringResource(R.string.reminder_inactive))
                        AlarmScheduleResult.SkippedNoPermission -> {
                            Text(stringResource(R.string.reminder_blocked))
                            TextButton(onClick = {
                                context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                            }) { Text(stringResource(R.string.reminder_settings)) }
                        }
                        else -> Unit
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = { step = 1 }) {
                    Text(stringResource(R.string.reminder_choose_time))
                }
            },
            dismissButton = { TextButton(enabled = !saving, onClick = close) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
