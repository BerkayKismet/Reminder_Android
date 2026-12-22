package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.example.lifeos.R
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.model.isAwayOn
import com.example.lifeos.ui.settings.SettingsUserAction
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AwayModeSettings(preferences: UserPreferences, onAction: (SettingsUserAction) -> Unit) {
    val today by produceState(LocalDate.now()) {
        while (true) {
            value = LocalDate.now()
            delay(30_000L)
        }
    }
    val enabled = preferences.isAwayOn(today)
    var choosingDate by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_away_mode))
            Text(
                text = stringResource(R.string.settings_away_mode_hint),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = { onAction(SettingsUserAction.SetAwayModeEnabled(it)) },
        )
    }
    if (!enabled) return

    val returnDate = preferences.awayReturnDate
    val label = returnDate?.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr-TR")))
    TextButton(onClick = { choosingDate = true }) {
        Text(
            if (label == null) stringResource(R.string.settings_away_choose_return)
            else stringResource(R.string.settings_away_return_on, label),
        )
    }
    if (returnDate != null) {
        TextButton(onClick = { onAction(SettingsUserAction.SetAwayReturnDate(null)) }) {
            Text(stringResource(R.string.settings_away_clear_return))
        }
    }
    if (!choosingDate) return

    val picker = rememberDatePickerState(
        initialSelectedDateMillis = (returnDate ?: today.plusDays(1))
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                Instant.ofEpochMilli(utcTimeMillis).atOffset(ZoneOffset.UTC).toLocalDate() > today
        },
    )
    val selected = picker.selectedDateMillis?.let {
        Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate()
    }
    DatePickerDialog(
        onDismissRequest = { choosingDate = false },
        confirmButton = {
            TextButton(
                enabled = selected != null && selected > today,
                onClick = {
                    if (selected != null) onAction(SettingsUserAction.SetAwayReturnDate(selected))
                    choosingDate = false
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = { choosingDate = false }) { Text(stringResource(R.string.cancel)) }
        },
    ) { DatePicker(state = picker) }
}
