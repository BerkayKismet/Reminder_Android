package com.example.lifeos.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.lifeos.domain.model.FocusPhase
import com.example.lifeos.domain.model.FocusSession
import com.example.lifeos.domain.repository.FocusSessionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.map

private val Context.focusDataStore by preferencesDataStore(name = "focus_session")

class DefaultFocusSessionRepository @Inject constructor(
    @ApplicationContext context: Context,
) : FocusSessionRepository {
    private val store = context.focusDataStore
    override val session = store.data.map { it.toSession() }

    override suspend fun update(transform: (FocusSession?) -> FocusSession?) {
        store.edit { preferences ->
            val updated = transform(preferences.toSession())
            preferences.clear()
            if (updated != null) {
                preferences[taskId] = updated.taskId
                preferences[remaining] = updated.remainingWhenPausedMillis
                preferences[planned] = updated.plannedDurationMillis
                updated.endsAtMillis?.let { preferences[end] = it }
                preferences[phase] = updated.phase.name
                preferences[workMinutes] = updated.workMinutes
                preferences[breakMinutes] = updated.breakMinutes
                preferences[totalRounds] = updated.totalRounds
                preferences[currentRound] = updated.currentRound
                preferences[accumulatedWork] = updated.accumulatedWorkMillis
            }
        }
    }

    private fun Preferences.toSession(): FocusSession? {
        val id = this[taskId] ?: return null
        val remainingMs = this[remaining] ?: return null
        val plannedMs = this[planned] ?: remainingMs
        return FocusSession(
            taskId = id,
            remainingWhenPausedMillis = remainingMs,
            endsAtMillis = this[end],
            plannedDurationMillis = plannedMs,
            phase = this[phase]?.let { runCatching { FocusPhase.valueOf(it) }.getOrNull() }
                ?: FocusPhase.WORK,
            workMinutes = this[workMinutes] ?: ((plannedMs / 60_000L).toInt().coerceAtLeast(1)),
            breakMinutes = this[breakMinutes] ?: 0,
            totalRounds = this[totalRounds] ?: 1,
            currentRound = this[currentRound] ?: 1,
            accumulatedWorkMillis = this[accumulatedWork] ?: 0L,
        )
    }

    private companion object {
        val taskId = longPreferencesKey("task_id")
        val remaining = longPreferencesKey("remaining_ms")
        val end = longPreferencesKey("end_ms")
        val planned = longPreferencesKey("planned_ms")
        val phase = stringPreferencesKey("phase")
        val workMinutes = intPreferencesKey("work_minutes")
        val breakMinutes = intPreferencesKey("break_minutes")
        val totalRounds = intPreferencesKey("total_rounds")
        val currentRound = intPreferencesKey("current_round")
        val accumulatedWork = longPreferencesKey("accumulated_work_ms")
    }
}
