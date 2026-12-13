package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.FocusSessionRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import kotlinx.coroutines.delay
import java.time.LocalTime

@Composable
fun FocusScreen(
    task: Task?,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onComplete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val canFocus = FocusSessionRules.canFocus(task)
    var selectedMinutes by remember(task?.id) {
        mutableIntStateOf(FocusSessionRules.resolveDurationMinutes(null, task))
    }
    var endsAtMillis by remember(task?.id) { mutableLongStateOf(0L) }
    var running by remember(task?.id) { mutableStateOf(value = false) }
    var remainingSeconds by remember { mutableIntStateOf(0) }

    val quietNote = remember(preferences.quietHoursEnabled, preferences.quietHoursStart, preferences.quietHoursEnd) {
        FocusSessionRules.quietHoursNote(
            enabled = preferences.quietHoursEnabled,
            start = preferences.quietHoursStart,
            end = preferences.quietHoursEnd,
            now = LocalTime.now(),
        )
    }

    LaunchedEffect(running, endsAtMillis) {
        if (!running || endsAtMillis <= 0L) return@LaunchedEffect
        while (true) {
            val left = ((endsAtMillis - System.currentTimeMillis()) / 1000L).toInt()
            remainingSeconds = left.coerceAtLeast(0)
            if (left <= 0) {
                running = false
                break
            }
            delay(250)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.focus_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!canFocus || task == null) {
                Text(
                    text = stringResource(R.string.focus_unavailable),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )

            if (quietNote.quietHoursActive) {
                Text(
                    text = stringResource(R.string.focus_quiet_hours_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!running) {
                Text(
                    text = stringResource(R.string.estimated_minutes_label),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FocusSessionRules.PRESET_MINUTES) { minutes ->
                        FilterChip(
                            selected = selectedMinutes == minutes,
                            onClick = { selectedMinutes = minutes },
                            label = {
                                Text(stringResource(R.string.focus_minutes, minutes))
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val duration = FocusSessionRules.resolveDurationMinutes(
                            selectedMinutes,
                            task,
                        )
                        selectedMinutes = duration
                        endsAtMillis = System.currentTimeMillis() + duration * 60_000L
                        remainingSeconds = duration * 60
                        running = true
                    },
                ) {
                    Text(stringResource(R.string.focus_start))
                }
            } else {
                val minutes = remainingSeconds / 60
                val seconds = remainingSeconds % 60
                Text(
                    text = stringResource(R.string.focus_remaining, minutes, seconds),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(
                        onClick = {
                            running = false
                            endsAtMillis = 0L
                        },
                    ) {
                        Text(stringResource(R.string.focus_stop))
                    }
                    Button(
                        onClick = {
                            running = false
                            onComplete(task.id)
                        },
                    ) {
                        Text(stringResource(R.string.notification_complete))
                    }
                }
            }
        }
    }
}
