package com.example.lifeos.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.lifeos.domain.TodayFocusRules
import com.example.lifeos.domain.repository.TodayFocusRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class DefaultTodayFocusRepository internal constructor(
    private val store: DataStore<Preferences>,
) : TodayFocusRepository {
    @Inject constructor(@ApplicationContext context: Context) : this(context.dataStore)

    override fun observePinnedIds(date: LocalDate) = store.data.map { preferences ->
        if (preferences[pinnedDate] == date.toEpochDay()) {
            sanitize(preferences[pinnedTasks].orEmpty().split(',').mapNotNull(String::toLongOrNull))
        } else {
            emptyList()
        }
    }.distinctUntilChanged()

    override suspend fun savePinnedIds(date: LocalDate, taskIds: List<Long>) {
        store.edit { preferences ->
            preferences[pinnedDate] = date.toEpochDay()
            preferences[pinnedTasks] = sanitize(taskIds).joinToString(",")
        }
    }

    private fun sanitize(ids: List<Long>) =
        ids.filter { it > 0 }.distinct().take(TodayFocusRules.DEFAULT_LIMIT)

    private companion object {
        val pinnedDate = longPreferencesKey("today_focus_pinned_date")
        val pinnedTasks = stringPreferencesKey("today_focus_pinned_tasks")
    }
}
