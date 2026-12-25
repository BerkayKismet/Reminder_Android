package com.example.lifeos.ui.screens

import androidx.compose.runtime.mutableLongStateOf
import com.example.lifeos.domain.WorkAvailability
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.PlanAvailabilityFinder
import com.example.lifeos.domain.PlanInterval
import com.example.lifeos.domain.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val MinutesPerDay = 24 * 60

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanAvailabilityDialog(
    initialDate: LocalDate,
    tasks: List<Task>,
    onClose: () -> Unit,
    initialDurationMinutes: Int = 30,
    selectedInterval: PlanInterval? = null,
    workAvailability: WorkAvailability = WorkAvailability(),
) {
    var dateEpochDay by rememberSaveable { mutableLongStateOf(initialDate.toEpochDay()) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var duration by rememberSaveable { mutableStateOf(initialDurationMinutes.toString()) }
    var preparation by rememberSaveable { mutableStateOf("0") }
    var travel by rememberSaveable { mutableStateOf("0") }
    val date = LocalDate.ofEpochDay(dateEpochDay)

    if (pickingDate) {
        PlanAvailabilityDatePicker(
            date = date,
            onDateChange = {
                dateEpochDay = it.toEpochDay()
                pickingDate = false
            },
            onClose = { pickingDate = false },
        )
        return
    }

    val durationMinutes = duration.toIntOrNull()?.takeIf { it in 1..MinutesPerDay }
    val preparationMinutes = preparation.ifEmpty { "0" }.toIntOrNull()?.takeIf { it in 0..MinutesPerDay }
    val travelMinutes = travel.ifEmpty { "0" }.toIntOrNull()?.takeIf { it in 0..MinutesPerDay }
    val availability = remember(tasks, date, durationMinutes, preparationMinutes, travelMinutes, workAvailability) {
        if (durationMinutes != null && preparationMinutes != null && travelMinutes != null) {
            PlanAvailabilityFinder.forDay(tasks, date, durationMinutes, preparationMinutes, travelMinutes, workAvailability)
        } else {
            null
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val dayFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val timeFormat = remember(locale) { DateTimeFormatter.ofPattern("HH:mm", locale) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.plan_availability_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = { pickingDate = true }) {
                    Text(stringResource(R.string.plan_availability_date, date.format(dayFormat)))
                }
                AvailabilityMinutesField(R.string.plan_availability_duration, duration, durationMinutes == null) {
                    duration = it
                }
                AvailabilityMinutesField(R.string.plan_availability_preparation, preparation, preparationMinutes == null) {
                    preparation = it
                }
                AvailabilityMinutesField(R.string.plan_availability_travel, travel, travelMinutes == null) {
                    travel = it
                }
                Text(stringResource(R.string.plan_availability_buffer_hint))
                if (availability != null) {
                    if (selectedInterval != null && selectedInterval in availability.availableIntervals) {
                        Text(
                            stringResource(R.string.plan_availability_selected, selectedInterval.display(timeFormat)),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    Text(
                        stringResource(R.string.plan_availability_conflicts),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (availability.conflicts.isEmpty()) {
                        Text(stringResource(R.string.plan_availability_no_conflicts))
                    }
                    availability.conflicts.forEach { conflict ->
                        Text(
                            stringResource(
                                R.string.plan_availability_conflict_row,
                                conflict.first.title,
                                conflict.second.title,
                                conflict.overlap.display(timeFormat),
                            ),
                        )
                    }
                    Text(
                        stringResource(R.string.plan_availability_slots),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (availability.availableIntervals.isEmpty()) {
                        Text(stringResource(R.string.plan_availability_no_slots))
                        TextButton(onClick = { pickingDate = true }) {
                            Text(stringResource(R.string.plan_availability_other_date))
                        }
                    }
                    availability.availableIntervals.forEach { Text(it.display(timeFormat)) }
                } else {
                    Text(
                        stringResource(R.string.plan_availability_invalid_minutes),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanAvailabilityDatePicker(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    onClose: () -> Unit,
) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(
                enabled = picker.selectedDateMillis != null,
                onClick = {
                    picker.selectedDateMillis?.let {
                        onDateChange(Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate())
                    }
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
        },
    ) { DatePicker(state = picker) }
}

@Composable
internal fun AvailabilityMinutesField(
    label: Int,
    value: String,
    isError: Boolean,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it in '0'..'9' }.take(4)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

internal fun PlanInterval.display(formatter: DateTimeFormatter): String {
    val endTime = if (end.toLocalDate() != start.toLocalDate()) "24:00" else end.format(formatter)
    return "${start.format(formatter)} – $endTime"
}
