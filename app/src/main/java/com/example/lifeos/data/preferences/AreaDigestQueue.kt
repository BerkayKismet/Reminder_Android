package com.example.lifeos.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.lifeos.domain.model.Task
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import javax.inject.Singleton

internal val digestCategoryIdsKey = stringSetPreferencesKey("daily_digest_category_ids")
internal val digestQueueKey = stringSetPreferencesKey("daily_digest_queue")

@Singleton
class AreaDigestQueue @Inject constructor(@ApplicationContext private val context: Context) {
    internal val deliveryLock = Mutex()

    suspend fun enqueue(task: Task, triggerMillis: Long): Boolean {
        val entry = Entry(task.categoryId, task.id, task.scheduleKey(), triggerMillis).encode()
        val preferences = context.dataStore.edit { prefs ->
            if (prefs[digestEnabledKey] == true &&
                task.categoryId.toString() in prefs[digestCategoryIdsKey].orEmpty()
            ) {
                prefs[digestQueueKey] = prefs[digestQueueKey].orEmpty() + entry
            }
        }
        return entry in preferences[digestQueueKey].orEmpty()
    }

    internal suspend fun pending(): List<Entry> =
        context.dataStore.data.first()[digestQueueKey].orEmpty().mapNotNull(Entry::decode)

    internal suspend fun acknowledge(entries: Collection<Entry>) {
        context.dataStore.edit { prefs ->
            prefs[digestQueueKey] = prefs[digestQueueKey].orEmpty() - entries.map(Entry::encode).toSet()
        }
    }

    internal suspend fun discard(taskId: Long) {
        context.dataStore.edit { prefs ->
            val queue = prefs[digestQueueKey] ?: return@edit
            prefs[digestQueueKey] = queue.filterNot { Entry.decode(it)?.taskId == taskId }.toSet()
        }
    }

    internal data class Entry(
        val categoryId: Long,
        val taskId: Long,
        val scheduleKey: String,
        val triggerMillis: Long,
    ) {
        fun matches(task: Task): Boolean =
            task.categoryId == categoryId && task.id == taskId && task.scheduleKey() == scheduleKey

        fun encode(): String = "$categoryId|$taskId|$scheduleKey|$triggerMillis"

        companion object {
            fun decode(value: String): Entry? {
                val fields = value.split('|')
                if (fields.size != 4) return null
                return Entry(
                    categoryId = fields[0].toLongOrNull() ?: return null,
                    taskId = fields[1].toLongOrNull() ?: return null,
                    scheduleKey = fields[2],
                    triggerMillis = fields[3].toLongOrNull() ?: return null,
                )
            }
        }
    }
}

private fun Task.scheduleKey(): String =
    listOf(createdAt, date, notificationTime, remindBeforeOffsets, scheduleZoneId).joinToString(";")
