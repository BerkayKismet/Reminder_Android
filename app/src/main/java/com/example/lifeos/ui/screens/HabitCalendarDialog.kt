package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.model.isHabitPausedOn
import com.example.lifeos.domain.model.HabitUnit
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.HabitAmountEdit
import com.example.lifeos.ui.components.CalendarView
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val HabitUnit.labelRes: Int
    get() = when (this) {
        HabitUnit.COUNT -> R.string.habit_unit_count
        HabitUnit.PAGE -> R.string.habit_unit_page
        HabitUnit.MINUTE -> R.string.habit_unit_minute
    }

@Composable
internal fun HabitCalendarDialog(
    habit: Task,
    logs: List<HabitCompletion>,
    onDismiss: () -> Unit,
    onPauseChange: (HabitPause?, (Boolean) -> Unit) -> Unit,
    onEdit: (LocalDate, HabitAmountEdit, (Boolean) -> Unit) -> Unit,
) {
    val today = LocalDate.now()
    var dateText by rememberSaveable(habit.id) { mutableStateOf(today.toString()) }
    val date = LocalDate.parse(dateText)
    val dateLabel = date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr-TR")))
    val byDate = remember(habit.id, logs) { logs.filter { it.habitId == habit.id }.associateBy { it.date } }
    val isPaused = habit.isHabitPausedOn(date)
    val log = byDate[date]
    val count = log?.count ?: 0
    val unit = stringResource(HabitUnit.from(habit.habitUnit).labelRes)
    var input by remember(habit.id, dateText) { mutableStateOf("") }
    var editTotal by remember(habit.id, dateText) { mutableStateOf(false) }
    var expected by remember(habit.id, dateText) { mutableStateOf<HabitCompletion?>(null) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember(habit.id, dateText) { mutableStateOf(false) }
    val amount = input.toIntOrNull()

    fun submit(edit: HabitAmountEdit) {
        saving = true
        failed = false
        onEdit(date, edit) { success ->
            saving = false
            failed = !success
            if (success) {
                input = ""
                editTotal = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(habit.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CalendarView(
                    selectedDate = date,
                    onDateSelected = { if (!saving) dateText = it.toString() },
                    recordedDates = byDate.keys,
                    contentPadding = 0.dp,
                    latestDate = today,
                )
                Text(dateLabel, style = MaterialTheme.typography.titleSmall)
                HabitPauseControls(habit, today, saving, onPauseChange)
                if (isPaused) {
                    Text(stringResource(R.string.habit_pause_day))
                } else {
                    Text(stringResource(R.string.habit_calendar_progress, count, habit.habitTargetPerDay, unit))
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving,
                        label = {
                            Text(stringResource(if (editTotal) R.string.habit_calendar_edit_total else R.string.habit_calendar_amount))
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (log != null && !editTotal) {
                            TextButton(
                                enabled = !saving,
                                onClick = {
                                    expected = log
                                    input = count.toString()
                                    failed = false
                                    editTotal = true
                                },
                            ) { Text(stringResource(R.string.habit_calendar_edit_total)) }
                        }
                        val last = log?.amounts?.lastOrNull()
                        if (log != null && last != null && !editTotal) {
                            TextButton(
                                enabled = !saving,
                                onClick = { submit(HabitAmountEdit.UndoLast(log)) },
                            ) { Text(stringResource(R.string.habit_calendar_undo, last)) }
                        }
                    }
                }
                if (failed) {
                    Text(
                        stringResource(R.string.habit_calendar_write_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            if (!isPaused) TextButton(
                enabled = !saving && amount != null &&
                    (if (editTotal) amount >= 0 else amount in 1..Int.MAX_VALUE - count),
                onClick = {
                    val value = checkNotNull(amount)
                    if (editTotal) {
                        if (failed) expected = log
                        submit(HabitAmountEdit.SetTotal(value, expected))
                    } else {
                        submit(HabitAmountEdit.Add(value))
                    }
                },
            ) {
                Text(stringResource(if (editTotal) R.string.habit_calendar_save else R.string.habit_calendar_add))
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) {
                Text(stringResource(R.string.habit_calendar_close))
            }
        },
    )
}
