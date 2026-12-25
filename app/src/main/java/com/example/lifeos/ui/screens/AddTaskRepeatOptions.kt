package com.example.lifeos.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.FlexibleRepeatRules
import com.example.lifeos.domain.RepeatOccurrenceCalculator
import com.example.lifeos.domain.model.MonthlyRepeatPattern
import com.example.lifeos.domain.model.RepeatType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

@StringRes
internal fun RepeatType.repeatLabel(): Int = when (this) {
    RepeatType.NONE -> R.string.repeat_none
    RepeatType.DAILY -> R.string.repeat_daily
    RepeatType.WEEKLY -> R.string.repeat_weekly
    RepeatType.MONTHLY -> R.string.repeat_monthly
    RepeatType.YEARLY -> R.string.repeat_yearly
    RepeatType.CUSTOM -> R.string.repeat_custom
    RepeatType.AFTER_COMPLETION -> R.string.repeat_after_completion
}

@Composable
internal fun AddTaskRepeatOptions(state: AddTaskEditorState, onPickEndDate: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.repeatType == RepeatType.WEEKLY) {
            Text(stringResource(R.string.repeat_weekdays))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayOfWeek.entries.forEach { day ->
                    val bit = FlexibleRepeatRules.bit(day)
                    val mask = state.repeatOptions.weekDaysMask
                    FilterChip(
                        selected = mask and bit != 0,
                        onClick = { state.repeatOptions = state.repeatOptions.copy(weekDaysMask = mask xor bit) },
                        label = { Text(day.getDisplayName(TextStyle.FULL, locale)) },
                    )
                }
            }
        }
        if (state.repeatType == RepeatType.MONTHLY) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MonthlyRepeatPattern.entries.forEach { pattern ->
                    val label = when (pattern) {
                        MonthlyRepeatPattern.DAY_OF_MONTH -> R.string.repeat_monthly_same_day
                        MonthlyRepeatPattern.LAST_WORKDAY -> R.string.repeat_monthly_last_workday
                        MonthlyRepeatPattern.SECOND_MONDAY -> R.string.repeat_monthly_second_monday
                    }
                    FilterChip(
                        selected = state.repeatOptions.monthlyPattern == pattern,
                        onClick = { state.repeatOptions = state.repeatOptions.copy(monthlyPattern = pattern) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        }
        val end = state.repeatOptions.endDate
        Row {
            TextButton(onClick = onPickEndDate, modifier = Modifier.weight(1f)) {
                Text(
                    if (end == null) stringResource(R.string.repeat_end_date)
                    else stringResource(R.string.repeat_end_date_value, end.format(formatter)),
                )
            }
            if (end != null) {
                TextButton(onClick = { state.repeatOptions = state.repeatOptions.copy(endDate = null) }) {
                    Text(stringResource(R.string.repeat_clear_end_date))
                }
            }
        }
        val invalidEnd = state.repeatEndInvalid()
        if (invalidEnd) {
            Text(
                stringResource(R.string.repeat_invalid_end),
                color = MaterialTheme.colorScheme.error,
            )
        }
        val invalidCount = state.repeatCountInvalid()
        OutlinedTextField(
            value = state.repeatCountText,
            onValueChange = { state.repeatCountText = it.filter { char -> char in '0'..'9' } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.repeat_total_occurrences)) },
            supportingText = {
                Text(stringResource(if (invalidCount) R.string.repeat_invalid_count else R.string.repeat_count_help))
            },
            singleLine = true,
            isError = invalidCount,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        val start = state.seriesStart()
        if (state.repeatType == RepeatType.AFTER_COMPLETION) {
            Text(stringResource(R.string.repeat_after_completion_help))
        } else if (start != null && !invalidCount && !invalidEnd) {
            val today = LocalDate.now()
            val dates = RepeatOccurrenceCalculator.seriesDates(
                start, state.repeatType, state.repeatInterval(), state.currentRepeatOptions(),
            ).filter { !it.isBefore(today) }.take(5).toList()
            Text(stringResource(R.string.repeat_preview), style = MaterialTheme.typography.titleSmall)
            if (dates.isEmpty()) {
                Text(stringResource(R.string.repeat_preview_empty))
            }
            dates.forEach { Text(it.format(formatter)) }
        }
    }
}
