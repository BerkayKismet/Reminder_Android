package com.example.lifeos.notification

import android.content.Context
import androidx.core.content.edit
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskReminderReason
import com.example.lifeos.domain.model.TaskReminderState
import com.example.lifeos.domain.model.TaskReminderStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskReminderStore @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("task_reminder_status", Context.MODE_PRIVATE)
    private val revision = MutableStateFlow(0L)

    fun observe(task: Task) = revision.map { status(task) }.distinctUntilChanged()

    fun record(task: Task, status: TaskReminderStatus, pendingMillis: Long? = null) {
        preferences.edit {
            putString(
                "status_${task.id}",
                listOf(task.createdAt, status.state.name, status.timeMillis, status.reason?.name.orEmpty())
                    .joinToString("|"),
            )
            if (pendingMillis != null) putString("pending_${task.id}", "${task.createdAt}|$pendingMillis")
        }
        revision.update { it + 1 }
    }

    fun pendingIds(): List<Long> = preferences.all.keys.mapNotNull { key ->
        key.takeIf { it.startsWith("pending_") }?.removePrefix("pending_")?.toLongOrNull()
    }

    fun pending(task: Task): Long? {
        val stored = preferences.getString("pending_${task.id}", null) ?: return null
        return stored.takeIf { it.substringBefore('|').toLongOrNull() == task.createdAt }
            ?.substringAfter('|')?.toLongOrNull()
    }

    fun lastContextDelivery(task: Task): Long? {
        val stored = preferences.getString("context_delivery_${task.id}", null) ?: return null
        return stored.takeIf { it.substringBefore('|').toLongOrNull() == task.createdAt }
            ?.substringAfter('|')?.toLongOrNull()
    }

    fun recordContextDelivery(task: Task, millis: Long) {
        preferences.edit { putString("context_delivery_${task.id}", "${task.createdAt}|$millis") }
    }

    fun removePending(taskId: Long) {
        preferences.edit { remove("pending_$taskId") }
    }

    fun clear() {
        preferences.edit { clear() }
        revision.update { it + 1 }
    }

    private fun status(task: Task): TaskReminderStatus? {
        val fields = preferences.getString("status_${task.id}", null)?.split('|') ?: return null
        if (fields.size != 4 || fields[0].toLongOrNull() != task.createdAt) return null
        val state = TaskReminderState.entries.find { it.name == fields[1] } ?: return null
        val millis = fields[2].toLongOrNull() ?: return null
        val reason = TaskReminderReason.entries.find { it.name == fields[3] }
        return TaskReminderStatus(state, millis, reason)
    }
}
