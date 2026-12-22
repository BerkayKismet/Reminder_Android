package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.supportsHabitPause
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitPauseControls(
    habit: Task,
    today: LocalDate,
    disabled: Boolean,
    onChange: (HabitPause?, (Boolean) -> Unit) -> Unit,
) {
    if (!habit.supportsHabitPause) return
    val pause = habit.habitPauses.firstOrNull { it.end >= today }
    var choosing by rememberSaveable(habit.id) { mutableStateOf(false) }
    var saving by remember(habit.id) { mutableStateOf(false) }
    var failed by rememberSaveable(habit.id) { mutableStateOf(false) }

    fun submit(value: HabitPause?) {
        saving = true
        failed = false
        onChange(value) { success ->
            saving = false
            failed = !success
            if (success) choosing = false
        }
    }

    if (pause != null) {
        val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.forLanguageTag("tr-TR"))
        Text(stringResource(R.string.habit_pause_range, pause.start.format(formatter), pause.end.format(formatter)))
        TextButton(enabled = !saving && !disabled, onClick = { submit(null) }) {
            Text(stringResource(if (today in pause) R.string.habit_pause_resume else R.string.habit_pause_cancel))
        }
    } else {
        TextButton(enabled = !saving && !disabled, onClick = {
            choosing = true
            failed = false
        }) {
            Text(stringResource(R.string.habit_pause_action))
        }
    }
    if (failed && !choosing) {
        Text(stringResource(R.string.habit_pause_failed), color = MaterialTheme.colorScheme.error)
    }

    if (choosing) {
        val picker = rememberDateRangePickerState(selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis.toPickerDate() >= today
        })
        val start = picker.selectedStartDateMillis?.toPickerDate()
        val end = picker.selectedEndDateMillis?.toPickerDate()
        DatePickerDialog(
            onDismissRequest = { if (!saving) choosing = false },
            confirmButton = {
                TextButton(
                    enabled = !saving && start != null && end != null && start >= today && start <= end,
                    onClick = { if (start != null && end != null) submit(HabitPause(start, end)) },
                ) { Text(stringResource(R.string.habit_pause_action)) }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { choosing = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DateRangePicker(state = picker, modifier = Modifier.heightIn(max = 460.dp))
            if (failed) {
                Text(stringResource(R.string.habit_pause_failed), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun Long.toPickerDate(): LocalDate = Instant.ofEpochMilli(this).atOffset(ZoneOffset.UTC).toLocalDate()
