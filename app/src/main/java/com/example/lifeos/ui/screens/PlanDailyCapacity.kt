package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.lifeos.R
import com.example.lifeos.domain.DailyCapacityCalculator
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun PlanDailyCapacity(
    date: LocalDate,
    tasks: List<Task>,
    availableMinutes: Int,
    onAvailableMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    workMinutes: Int? = null,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    val capacity = remember(tasks, date, availableMinutes, workMinutes) {
        DailyCapacityCalculator.forDay(tasks, date, workMinutes ?: availableMinutes)
    }
    val locale = LocalConfiguration.current.locales[0]
    val dateLabel = remember(date, locale) {
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }

    OutlinedButton(
        modifier = modifier.fillMaxWidth(),
        onClick = {
            input = availableMinutes.toString()
            editing = true
        },
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.plan_capacity_title, dateLabel),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                stringResource(
                    R.string.plan_capacity_load,
                    capacity.plannedMinutes,
                    capacity.availableMinutes,
                ),
            )
            if (capacity.overflowMinutes > 0) {
                Text(
                    stringResource(R.string.plan_capacity_overflow, capacity.overflowMinutes),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (capacity.unknownDurationCount > 0) {
                Text(stringResource(R.string.plan_capacity_unknown, capacity.unknownDurationCount))
            }
        }
    }

    if (editing) {
        val validMinutes = input.toIntOrNull()
            ?.takeIf { it in 0..DailyCapacityCalculator.MAX_AVAILABLE_MINUTES }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.plan_capacity_edit)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.plan_capacity_minutes)) },
                    supportingText = {
                        Text(
                            stringResource(
                                if (validMinutes == null) R.string.plan_capacity_invalid
                                else R.string.work_availability_default_capacity_hint,
                            ),
                        )
                    },
                    singleLine = true,
                    isError = validMinutes == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = validMinutes != null,
                    onClick = {
                        if (validMinutes != null) {
                            onAvailableMinutesChange(validMinutes)
                            editing = false
                        }
                    },
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
