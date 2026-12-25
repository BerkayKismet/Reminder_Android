package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.WorkAvailability
import com.example.lifeos.domain.WorkDay
import com.example.lifeos.domain.WorkWindow
import com.example.lifeos.ui.TaskUserAction
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun WorkAvailabilityDialog(
    initialDate: LocalDate,
    availability: WorkAvailability,
    onAction: (TaskUserAction) -> Unit,
    onClose: () -> Unit,
) {
    var epochDay by rememberSaveable { mutableLongStateOf(initialDate.toEpochDay()) }
    var onlyDate by rememberSaveable { mutableStateOf(false) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(epochDay)
    val day = if (onlyDate) WorkDay.Exception(date) else WorkDay.Weekly(date.dayOfWeek)
    val locale = LocalConfiguration.current.locales[0]
    val dateLabel = date.format(DateTimeFormatter.ofPattern("d MMM yyyy, EEEE", locale))
    key(day) {
        val saved = availability.rules[day]
        val inherited = if (onlyDate) availability.rules[WorkDay.Weekly(date.dayOfWeek)] else null
        var input by rememberSaveable {
            mutableStateOf((saved ?: inherited).orEmpty().joinToString("\n") {
                "${minuteLabel(it.startMinute)}-${minuteLabel(it.endMinute)}"
            })
        }
        var busy by remember { mutableStateOf(false) }
        var failed by rememberSaveable { mutableStateOf(false) }
        val windows = remember(input) { parseWorkWindows(input) }
        fun save(windows: List<WorkWindow>?) {
            busy = true
            failed = false
            onAction(TaskUserAction.SetWorkWindows(day, windows) { success ->
                busy = false
                if (success) onClose() else failed = true
            })
        }
        AlertDialog(
            onDismissRequest = { if (!busy) onClose() },
            title = { Text(stringResource(R.string.work_availability_title)) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(enabled = !busy, onClick = { pickingDate = true }) {
                        Text(dateLabel)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !onlyDate,
                            enabled = !busy,
                            onClick = { onlyDate = false },
                            label = { Text(stringResource(R.string.work_availability_weekly)) },
                        )
                        FilterChip(
                            selected = onlyDate,
                            enabled = !busy,
                            onClick = { onlyDate = true },
                            label = { Text(stringResource(R.string.work_availability_exception)) },
                        )
                    }
                    Text(stringResource(if (saved == null) R.string.work_availability_inherited else R.string.work_availability_custom))
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            failed = false
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.work_availability_ranges)) },
                        maxLines = 5,
                        isError = windows == null,
                        supportingText = {
                            Text(stringResource(
                                if (windows == null) R.string.work_availability_invalid
                                else R.string.work_availability_format,
                            ))
                        },
                    )
                    if (saved != null) {
                        TextButton(enabled = !busy, onClick = { save(null) }) {
                            Text(stringResource(R.string.work_availability_reset))
                        }
                    }
                    if (failed) {
                        Text(
                            stringResource(R.string.work_availability_save_failed),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !busy && windows != null, onClick = { windows?.let(::save) }) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = onClose) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (pickingDate) {
        PlanAvailabilityDatePicker(
            date = date,
            onDateChange = {
                epochDay = it.toEpochDay()
                pickingDate = false
            },
            onClose = { pickingDate = false },
        )
    }
}

internal fun parseWorkWindows(input: String): List<WorkWindow>? {
    val windows = input.lines().filter { it.isNotBlank() }.map { line ->
        val pieces = line.split('-', limit = 2)
        val start = pieces.first().toMinute() ?: return null
        val end = pieces.getOrNull(1)?.toMinute() ?: return null
        if (start >= end) return null
        WorkWindow(start, end)
    }.toList()
    return windows.sortedBy { it.startMinute }.takeIf(WorkAvailability::validWindows)
}

private val workTimePattern = Regex("([0-9]{1,2}):([0-9]{2})")

private fun String.toMinute(): Int? {
    val match = workTimePattern.matchEntire(trim()) ?: return null
    val hour = match.groupValues[1].toInt()
    val minute = match.groupValues[2].toInt()
    return when {
        hour == 24 && minute == 0 -> 1440
        hour in 0..23 && minute in 0..59 -> hour * 60 + minute
        else -> null
    }
}

private fun minuteLabel(minute: Int): String =
    String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)
