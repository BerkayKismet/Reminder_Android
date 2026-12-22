package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun ContextReminderPolicyFields(state: AddTaskEditorState) {
    val policy = state.contextReminderPolicy
    Text(stringResource(R.string.context_policy_days))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (day in DayOfWeek.entries) {
            val selected = day in policy.days
            FilterChip(
                selected = selected,
                enabled = !selected || policy.days.size > 1,
                onClick = {
                    val days = if (selected) policy.days - day else policy.days + day
                    state.contextReminderPolicy = policy.copy(days = days)
                },
                label = { Text(day.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("tr-TR"))) },
            )
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ContextPolicyTime(R.string.context_policy_start, policy.start) {
            state.contextReminderPolicy = policy.copy(start = it)
        }
        ContextPolicyTime(R.string.context_policy_end, policy.end) {
            state.contextReminderPolicy = policy.copy(end = it)
        }
    }
    if (policy.start == policy.end) {
        Text(stringResource(R.string.context_policy_all_day))
    } else if (policy.end < policy.start) {
        Text(stringResource(R.string.context_policy_overnight))
    }

    OutlinedTextField(
        value = policy.cooldownMinutes?.toString().orEmpty(),
        onValueChange = { input ->
            val minutes = input.toIntOrNull()
            if (input.isEmpty() || (minutes != null && minutes in 0..1440)) {
                state.contextReminderPolicy = policy.copy(cooldownMinutes = minutes)
            }
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.context_policy_cooldown)) },
        supportingText = { Text(stringResource(R.string.context_policy_cooldown_hint)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContextPolicyTime(label: Int, time: LocalTime, onChange: (LocalTime) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(label)
    TextButton(onClick = { open = true }) {
        Text(stringResource(R.string.context_policy_time, title, time.format(DateTimeFormatter.ofPattern("HH:mm"))))
    }
    if (open) {
        val picker = rememberTimePickerState(time.hour, time.minute, is24Hour = true)
        TimePickerDialog(
            title = title,
            onCancel = { open = false },
            onConfirm = {
                onChange(LocalTime.of(picker.hour, picker.minute))
                open = false
            },
        ) { TimePicker(state = picker) }
    }
}
