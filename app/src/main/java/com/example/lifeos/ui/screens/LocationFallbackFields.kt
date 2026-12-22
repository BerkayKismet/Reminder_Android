package com.example.lifeos.ui.screens

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.lifeos.R
import com.example.lifeos.domain.LocationFallbackRules
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun LocationFallbackFields(state: AddTaskEditorState) {
    val fallback = state.contextReminderPolicy.locationFallbackAt
    Text(stringResource(R.string.location_fallback_hint))
    ContextPolicyTime(
        R.string.location_fallback_time,
        fallback?.toLocalTime() ?: state.notificationTime,
    ) { time ->
        state.contextReminderPolicy = state.contextReminderPolicy.copy(
            locationFallbackAt = LocationFallbackRules.nextAt(time, LocalDateTime.now()),
        )
    }
    if (fallback != null) {
        val format = DateTimeFormatter.ofPattern("d MMMM yyyy HH:mm", Locale.forLanguageTag("tr-TR"))
        Text(stringResource(R.string.location_fallback_selected, fallback.format(format)))
        TextButton(onClick = {
            state.contextReminderPolicy = state.contextReminderPolicy.copy(locationFallbackAt = null)
        }) {
            Text(stringResource(R.string.location_fallback_remove))
        }
    }
}
