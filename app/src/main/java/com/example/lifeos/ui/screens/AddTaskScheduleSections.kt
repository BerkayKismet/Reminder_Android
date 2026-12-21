package com.example.lifeos.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.window.Dialog
import com.example.lifeos.R
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.RepeatType
import java.time.format.DateTimeFormatter

@Composable
internal fun AddTaskAllDaySection(state: AddTaskEditorState) {
    val days = state.allDayEventDays
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.event_all_day),
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = days != null,
            onCheckedChange = { state.allDayEventDays = if (it) 1 else null },
        )
    }
    if (days != null) {
        OutlinedTextField(
            value = days.takeIf { it > 0 }?.toString().orEmpty(),
            onValueChange = { input ->
                val digits = input.filter(Char::isDigit)
                if (digits.isEmpty()) {
                    state.allDayEventDays = 0
                } else {
                    digits.toIntOrNull()?.let { state.allDayEventDays = it }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.event_all_day_duration)) },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
            ),
            singleLine = true,
        )
    }
}

private val remindBeforeOptions = ReminderOffsets.OPTIONS

@Composable
internal fun AddTaskDeadlineSection(
    state: AddTaskEditorState,
    onPickDate: () -> Unit,
) {
    val deadline = state.deadlineDate
    Row {
        TextButton(onClick = onPickDate) {
            Text(
                if (deadline == null) {
                    stringResource(R.string.task_deadline_add)
                } else {
                    stringResource(
                        R.string.task_deadline_label,
                        deadline.format(DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)),
                    )
                },
            )
        }
        if (deadline != null) {
            TextButton(onClick = { state.deadlineDate = null }) {
                Text(stringResource(R.string.task_deadline_clear))
            }
        }
    }
}

@Composable
internal fun AddTaskDateSection(
    state: AddTaskEditorState,
    onPickOtherDate: () -> Unit,
) {
    val today = java.time.LocalDate.now()
    val tomorrow = today.plusDays(1)
    val weekend = com.example.lifeos.domain.usecase.RescheduleTaskDateUseCase.nextWeekend(today)
    Text(
        text = stringResource(R.string.task_date_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 16.dp),
    ) {
        item {
            FilterChip(
                selected = state.taskDate == null,
                onClick = {
                    state.taskDate = null
                    state.planTime = null
                    state.hasNotification = false
                    state.isRepeating = false
                },
                label = { Text(stringResource(R.string.date_chip_undated)) },
            )
        }
        item {
            FilterChip(
                selected = state.taskDate == today,
                onClick = { state.taskDate = today },
                label = { Text(stringResource(R.string.date_chip_today)) },
            )
        }
        item {
            FilterChip(
                selected = state.taskDate == tomorrow,
                onClick = { state.taskDate = tomorrow },
                label = { Text(stringResource(R.string.date_chip_tomorrow)) },
            )
        }
        item {
            FilterChip(
                selected = state.taskDate == weekend &&
                    state.taskDate != today &&
                    state.taskDate != tomorrow,
                onClick = { state.taskDate = weekend },
                label = { Text(stringResource(R.string.date_chip_weekend)) },
            )
        }
        item {
            FilterChip(
                selected = state.taskDate != null &&
                    state.taskDate != today &&
                    state.taskDate != tomorrow &&
                    state.taskDate != weekend,
                onClick = onPickOtherDate,
                label = { Text(stringResource(R.string.date_chip_other)) },
            )
        }
    }
    Text(
        text = state.taskDate?.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
            ?: stringResource(R.string.undated_inbox_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

@Composable
internal fun AddTaskPlanTimeSection(
    state: AddTaskEditorState,
    onPickTime: () -> Unit,
) {
    val time = state.planTime
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onPickTime, modifier = Modifier.weight(1f)) {
            Text(
                if (time == null) {
                    stringResource(R.string.plan_time_unset)
                } else {
                    stringResource(R.string.plan_time_value, time.format(DateTimeFormatter.ofPattern("HH:mm")))
                },
            )
        }
        if (time != null) {
            TextButton(onClick = { state.planTime = null }) {
                Text(stringResource(R.string.plan_time_clear))
            }
        }
    }
}

@Composable
internal fun AddTaskNotificationSection(
    state: AddTaskEditorState,
    preferences: UserPreferences,
    includeNewOccurrences: Boolean,
    onPickTime: () -> Unit,
    onPickDate: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.send_notification),
            modifier = Modifier.weight(1f),
            fontSize = 16.sp,
        )
        Switch(
            checked = state.hasNotification && state.taskDate != null,
            onCheckedChange = { enabled ->
                if (state.taskDate == null) {
                    state.hasNotification = false
                } else {
                    state.hasNotification = enabled
                }
            },
            enabled = state.taskDate != null,
        )
    }
    if (state.hasNotification && state.taskDate != null) {
        AddTaskNotificationDetails(state = state, onPickTime = onPickTime)
        AddTaskNotificationPreview(state, preferences, includeNewOccurrences, onPickTime, onPickDate)
    }
}

@Composable
private fun AddTaskNotificationDetails(
    state: AddTaskEditorState,
    onPickTime: () -> Unit,
) {
    TextButton(onClick = onPickTime) {
        Text(
            stringResource(
                R.string.notification_time_value,
                state.notificationTime.format(DateTimeFormatter.ofPattern("HH:mm")),
            ),
        )
    }
    Text(
        text = stringResource(R.string.remind_before_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 4.dp),
    )
    Text(
        text = stringResource(R.string.remind_before_multi_hint),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 16.dp),
    ) {
        items(remindBeforeOptions) { minutes ->
            FilterChip(
                selected = state.remindBeforeOffsets.contains(minutes),
                onClick = {
                    state.remindBeforeOffsets = toggleReminderOffset(
                        current = state.remindBeforeOffsets,
                        minutes = minutes,
                    )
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
}

@Composable
internal fun AddTaskRepeatSection(state: AddTaskEditorState, onPickEndDate: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.repeating_task),
            modifier = Modifier.weight(1f),
            fontSize = 16.sp,
        )
        Switch(
            checked = state.isRepeating,
            onCheckedChange = { state.isRepeating = it },
        )
    }
    if (state.isRepeating) {
        AddTaskRepeatDetails(state = state)
        AddTaskRepeatOptions(state, onPickEndDate)
    }
}

@Composable
private fun AddTaskRepeatDetails(state: AddTaskEditorState) {
    Text(
        text = stringResource(R.string.repeat_type_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    RepeatType.entries.filter {
        it != RepeatType.NONE && (it != RepeatType.AFTER_COMPLETION || !state.hasExistingSeries)
    }.forEach { type ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = state.repeatType == type,
                    onClick = { state.repeatType = type },
                )
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = state.repeatType == type,
                onClick = { state.repeatType = type },
            )
            Text(
                text = stringResource(type.repeatLabel()),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
    if (state.repeatType == RepeatType.CUSTOM || state.repeatType == RepeatType.AFTER_COMPLETION) {
        OutlinedTextField(
            value = state.customInterval,
            onValueChange = { state.customInterval = it.filter { char -> char in '0'..'9' } },
            isError = state.completionIntervalInvalid(),
            label = {
                Text(stringResource(
                    if (state.repeatType == RepeatType.AFTER_COMPLETION) R.string.repeat_after_completion_days
                    else R.string.custom_interval_label,
                ))
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        )
    }
}

@Composable
internal fun AddTaskAttachmentsSection(
    attachments: List<Attachment>,
    onAddAttachment: (Uri, String?, String?) -> Unit,
    onDeleteAttachment: (Long) -> Unit,
) {
    val pickAttachment = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        onAddAttachment(uri, null, null)
    }
    Text(
        text = stringResource(R.string.attachments_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    if (attachments.isEmpty()) {
        Text(
            text = stringResource(R.string.attachments_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    } else {
        attachments.forEach { attachment ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = attachment.displayName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                IconButton(onClick = { onDeleteAttachment(attachment.id) }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.attachment_delete_cd),
                    )
                }
            }
        }
    }
    TextButton(
        onClick = { pickAttachment.launch(arrayOf("*/*")) },
        modifier = Modifier.padding(top = 4.dp),
    ) {
        Icon(
            imageVector = Icons.Default.AttachFile,
            contentDescription = null,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.attachment_add))
    }
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
internal fun TimePickerDialog(
    title: String? = null,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    toggle: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val dialogTitle = title ?: stringResource(R.string.select_time)
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            modifier = Modifier
                .width(IntrinsicSize.Min)
                .height(IntrinsicSize.Min)
                .background(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                ),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    text = dialogTitle,
                    style = MaterialTheme.typography.labelMedium,
                )
                content()
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .fillMaxWidth(),
                ) {
                    toggle()
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.cancel))
                    }
                    TextButton(onClick = onConfirm) {
                        Text(stringResource(R.string.ok))
                    }
                }
            }
        }
    }
}

private fun toggleReminderOffset(current: Set<Int>, minutes: Int): Set<Int> {
    return if (current.contains(minutes)) {
        if (current.size <= 1) current else current - minutes
    } else {
        current + minutes
    }
}
