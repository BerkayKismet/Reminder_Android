package com.example.lifeos.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
                updated.endsAtMillis?.let { preferences[end] = it }
            }
        }
    }

    private fun Preferences.toSession(): FocusSession? {
        val id = this[taskId] ?: return null
        return FocusSession(id, this[remaining] ?: return null, this[end])
    }

    private companion object {
        val taskId = longPreferencesKey("task_id")
        val remaining = longPreferencesKey("remaining_ms")
        val end = longPreferencesKey("end_ms")
    }
}
