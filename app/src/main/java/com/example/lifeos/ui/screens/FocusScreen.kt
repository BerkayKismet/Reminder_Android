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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.FocusCycleRules
import com.example.lifeos.domain.FocusHistoryRules
import com.example.lifeos.domain.FocusSessionRules
import com.example.lifeos.domain.model.FocusPhase
import com.example.lifeos.domain.model.FocusSession
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import kotlinx.coroutines.delay
import java.time.LocalTime

@Composable
fun FocusScreen(
    task: Task?,
    preferences: UserPreferences,
    session: FocusSession?,
    ready: Boolean,
    onStart: (taskId: Long, workMinutes: Int, breakMinutes: Int, rounds: Int) -> Unit,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onStop: (Long) -> Unit,
    onAdvancePhase: (Long) -> Unit,
    onSkipBreak: (Long) -> Unit,
    onLogMinutes: (Long, Int) -> Unit,
    onBack: () -> Unit,
    onComplete: (Long, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val canFocus = FocusSessionRules.canFocus(task)
    var selectedWorkMinutes by rememberSaveable(task?.id) {
        mutableIntStateOf(FocusSessionRules.resolveDurationMinutes(null, task))
    }
    var selectedBreakMinutes by rememberSaveable(task?.id) {
        mutableIntStateOf(FocusCycleRules.DEFAULT_BREAK_MINUTES)
    }
    var selectedRounds by rememberSaveable(task?.id) {
        mutableIntStateOf(FocusCycleRules.DEFAULT_ROUNDS)
    }
    var nowMillis by remember(session) { mutableLongStateOf(System.currentTimeMillis()) }
    var pendingPartialMinutes by remember { mutableStateOf<Int?>(null) }
    var showFinishedSummary by remember { mutableStateOf(false) }

    val remainingMillis = session?.remainingMillis(nowMillis) ?: 0L
    val remainingSeconds = ((remainingMillis + 999L) / 1_000L).toInt()
    val sessionWorkMinutes = session?.let {
        FocusCycleRules.totalWorkMinutes(it, nowMillis)
    } ?: 0
    val finishedSession = session?.takeIf {
        it.endsAtMillis == null &&
            it.remainingWhenPausedMillis == 0L &&
            it.plannedDurationMillis == 0L
    }
    val allRoundsDone = finishedSession != null

    val quietNote = remember(
        preferences.quietHoursEnabled,
        preferences.quietHoursStart,
        preferences.quietHoursEnd,
    ) {
        FocusSessionRules.quietHoursNote(
            enabled = preferences.quietHoursEnabled,
            start = preferences.quietHoursStart,
            end = preferences.quietHoursEnd,
            now = LocalTime.now(),
        )
    }

    LaunchedEffect(session) {
        val active = session ?: return@LaunchedEffect
        nowMillis = System.currentTimeMillis()
        if (allRoundsDone) {
            showFinishedSummary = true
            return@LaunchedEffect
        }
        if (active.endsAtMillis == null) return@LaunchedEffect
        while (active.remainingMillis(nowMillis) > 0L) {
            delay(250)
            nowMillis = System.currentTimeMillis()
        }
        nowMillis = System.currentTimeMillis()
        onAdvancePhase(active.taskId)
    }

    val totalLogged = task?.loggedMinutes?.coerceAtLeast(0) ?: 0
    val estimate = task?.estimatedMinutes?.takeIf { it > 0 }
    val comparison = FocusHistoryRules.comparison(
        loggedMinutes = totalLogged + sessionWorkMinutes,
        estimatedMinutes = estimate,
    )

    pendingPartialMinutes?.let { minutes ->
        AlertDialog(
            onDismissRequest = { pendingPartialMinutes = null },
            title = { Text(stringResource(R.string.focus_partial_title)) },
            text = {
                Text(stringResource(R.string.focus_partial_message, minutes))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        task?.id?.let { id ->
                            onLogMinutes(id, minutes)
                            onStop(id)
                        }
                        pendingPartialMinutes = null
                        onBack()
                    },
                ) {
                    Text(stringResource(R.string.focus_partial_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        task?.id?.let(onStop)
                        pendingPartialMinutes = null
                        onBack()
                    },
                ) {
                    Text(stringResource(R.string.focus_partial_discard))
                }
            },
        )
    }

    if (showFinishedSummary && finishedSession != null && task != null) {
        val saveableMinutes = (finishedSession.accumulatedWorkMillis / 60_000L).toInt()
            .coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { /* süre bitti; kaydet veya kapat seçilmeli */ },
            title = { Text(stringResource(R.string.focus_finished_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(
                            R.string.focus_finished_message,
                            saveableMinutes,
                        ),
                    )
                    FocusComparisonText(
                        loggedMinutes = totalLogged + saveableMinutes,
                        estimatedMinutes = estimate,
                        sessionMinutes = saveableMinutes,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (FocusHistoryRules.shouldOfferSave(saveableMinutes)) {
                            onLogMinutes(task.id, saveableMinutes)
                        }
                        onStop(task.id)
                        showFinishedSummary = false
                        onBack()
                    },
                ) {
                    Text(stringResource(R.string.focus_partial_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onStop(task.id)
                        showFinishedSummary = false
                        onBack()
                    },
                ) {
                    Text(stringResource(R.string.focus_partial_discard))
                }
            },
        )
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

            if (totalLogged > 0 || estimate != null) {
                FocusComparisonText(
                    loggedMinutes = comparison.loggedMinutes,
                    estimatedMinutes = comparison.estimatedMinutes,
                    sessionMinutes = if (session != null) sessionWorkMinutes else null,
                )
            }

            if (session == null) {
                FocusSetupChips(
                    label = stringResource(R.string.focus_work_label),
                    options = FocusSessionRules.PRESET_MINUTES,
                    selected = selectedWorkMinutes,
                    onSelect = { selectedWorkMinutes = it },
                    format = { stringResource(R.string.focus_minutes, it) },
                )
                FocusSetupChips(
                    label = stringResource(R.string.focus_break_label),
                    options = FocusCycleRules.BREAK_PRESET_MINUTES,
                    selected = selectedBreakMinutes,
                    onSelect = { selectedBreakMinutes = it },
                    format = { minutes ->
                        if (minutes == 0) {
                            stringResource(R.string.focus_break_none)
                        } else {
                            stringResource(R.string.focus_minutes, minutes)
                        }
                    },
                )
                FocusSetupChips(
                    label = stringResource(R.string.focus_rounds_label),
                    options = FocusCycleRules.ROUND_PRESETS,
                    selected = selectedRounds,
                    onSelect = { selectedRounds = it },
                    format = { stringResource(R.string.focus_rounds, it) },
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onStart(
                            task.id,
                            selectedWorkMinutes,
                            selectedBreakMinutes,
                            selectedRounds,
                        )
                    },
                    enabled = ready,
                ) {
                    Text(stringResource(R.string.focus_start))
                }
            } else if (!allRoundsDone) {
                Text(
                    text = stringResource(
                        if (session.phase == FocusPhase.BREAK) {
                            R.string.focus_phase_break
                        } else {
                            R.string.focus_phase_work
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (session.totalRounds > 1) {
                    Text(
                        text = stringResource(
                            R.string.focus_round_progress,
                            session.currentRound,
                            session.totalRounds,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val minutes = remainingSeconds / 60
                val seconds = remainingSeconds % 60
                Text(
                    text = stringResource(R.string.focus_remaining, minutes, seconds),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                if (sessionWorkMinutes > 0) {
                    Text(
                        text = stringResource(R.string.focus_elapsed, sessionWorkMinutes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (remainingMillis > 0) {
                        val paused = session.endsAtMillis == null
                        TextButton(
                            onClick = {
                                if (paused) onResume(task.id) else onPause(task.id)
                            },
                        ) {
                            Text(
                                stringResource(
                                    if (paused) R.string.focus_resume else R.string.focus_pause,
                                ),
                            )
                        }
                    }
                    if (session.phase == FocusPhase.BREAK) {
                        TextButton(onClick = { onSkipBreak(task.id) }) {
                            Text(stringResource(R.string.focus_skip_break))
                        }
                    }
                    TextButton(
                        onClick = {
                            val elapsed = FocusCycleRules.totalWorkMinutes(
                                session,
                                System.currentTimeMillis(),
                            )
                            if (FocusHistoryRules.shouldOfferSave(elapsed)) {
                                pendingPartialMinutes = elapsed
                            } else {
                                onStop(task.id)
                                onBack()
                            }
                        },
                    ) {
                        Text(stringResource(R.string.focus_stop))
                    }
                }
                Row {
                    Button(
                        onClick = {
                            val elapsed = FocusCycleRules.totalWorkMinutes(
                                session,
                                System.currentTimeMillis(),
                            )
                            onComplete(task.id, elapsed)
                        },
                    ) {
                        Text(stringResource(R.string.notification_complete))
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusSetupChips(
    label: String,
    options: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    format: @Composable (Int) -> String,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.fillMaxWidth(),
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { value ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(format(value)) },
            )
        }
    }
}

@Composable
private fun FocusComparisonText(
    loggedMinutes: Int,
    estimatedMinutes: Int?,
    sessionMinutes: Int? = null,
) {
    val estimate = estimatedMinutes?.takeIf { it > 0 }
    val text = when {
        estimate != null && sessionMinutes != null && sessionMinutes > 0 ->
            stringResource(
                R.string.focus_compare_with_session,
                loggedMinutes,
                estimate,
                sessionMinutes,
            )
        estimate != null ->
            stringResource(R.string.focus_compare, loggedMinutes, estimate)
        sessionMinutes != null && sessionMinutes > 0 ->
            stringResource(R.string.focus_logged_only_session, loggedMinutes, sessionMinutes)
        loggedMinutes > 0 ->
            stringResource(R.string.focus_logged_only, loggedMinutes)
        else -> return
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
