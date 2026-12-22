package com.example.lifeos.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationManagerCompat
import com.example.lifeos.R
import com.example.lifeos.domain.NotificationTriggerCalculator
import com.example.lifeos.domain.HabitReminderRules
import com.example.lifeos.domain.LocationFallbackRules
import com.example.lifeos.domain.scheduleZone
import java.time.ZoneId
import com.example.lifeos.domain.PrivateContentRules
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskReminderReason
import com.example.lifeos.domain.model.TaskReminderState
import com.example.lifeos.domain.model.TaskReminderStatus
import com.example.lifeos.domain.model.canSetOneTimeReminder
import com.example.lifeos.domain.model.oneTimeReminderRejection
import com.example.lifeos.domain.repository.TaskRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class AlarmScheduleResult {
    Scheduled,
    Skipped,
    SkippedPastTime,
    SkippedNoPermission
}

@Singleton
class TaskAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reminderStore: TaskReminderStore,
) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    @Synchronized
    fun scheduleNotification(task: Task): AlarmScheduleResult {
        val pending = reminderStore.pending(task)
        if (pending != null) {
            if (!HabitReminderRules.isPausedAt(task, pending)) return AlarmScheduleResult.Scheduled
            cancelNotification(task.id)
        }
        if (task.hasLocationContextTrigger) return scheduleLocationFallback(task)
        if (!UndatedInboxRules.canScheduleTimedAlarm(task)) {
            return AlarmScheduleResult.Skipped
        }
        val date = task.date ?: return AlarmScheduleResult.Skipped
        cancelSlots(task.id, CONTEXT_DEFER_REMINDER_INDEX)
        if (!canDeliverTaskReminders(context)) {
            return recordSkipped(task, AlarmScheduleResult.SkippedNoPermission)
        }

        val triggers = NotificationTriggerCalculator.triggers(
            date, task.notificationTime, task.remindBeforeOffsets, task.scheduleZone(),
        )
        var nextTrigger: Long? = null
        var sawPast = false
        var sawPaused = false

        val privatePlaceholder = context.getString(R.string.private_notification_title)
        val taskItem = PrivateContentRules.externalTitle(task, privatePlaceholder)
        val description = PrivateContentRules.externalDescription(task)
        triggers.forEachIndexed { index, triggerMillis ->
            if (HabitReminderRules.suppressesTimedReminder(task, triggerMillis)) {
                sawPaused = true
                return@forEachIndexed
            }
            when (
                scheduleAt(
                    taskId = task.id,
                    taskItem = taskItem,
                    description = description,
                    triggerMillis = triggerMillis,
                    reminderIndex = index,
                )
            ) {
                AlarmScheduleResult.Scheduled -> nextTrigger = minOf(nextTrigger ?: triggerMillis, triggerMillis)
                AlarmScheduleResult.SkippedPastTime -> sawPast = true
                AlarmScheduleResult.SkippedNoPermission ->
                    return AlarmScheduleResult.SkippedNoPermission
                AlarmScheduleResult.Skipped -> Unit
            }
        }

        return when {
            nextTrigger != null -> {
                reminderStore.record(task, TaskReminderStatus(TaskReminderState.PLANNED, nextTrigger))
                AlarmScheduleResult.Scheduled
            }
            sawPaused -> {
                reminderStore.record(task, TaskReminderStatus(TaskReminderState.SKIPPED, System.currentTimeMillis()))
                AlarmScheduleResult.Skipped
            }
            sawPast -> recordSkipped(task, AlarmScheduleResult.SkippedPastTime)
            else -> AlarmScheduleResult.Skipped
        }
    }

    private fun scheduleLocationFallback(task: Task): AlarmScheduleResult {
        val millis = LocationFallbackRules.triggerMillis(task, ZoneId.systemDefault())
            ?: return AlarmScheduleResult.Skipped
        if (millis <= System.currentTimeMillis()) return AlarmScheduleResult.SkippedPastTime
        val result = scheduleAtMillis(
            taskId = task.id,
            taskItem = "",
            description = "",
            triggerMillis = millis,
            reminderIndex = LOCATION_FALLBACK_REMINDER_INDEX,
            contextEventMillis = millis,
        )
        if (result == AlarmScheduleResult.Scheduled) {
            reminderStore.record(task, TaskReminderStatus(TaskReminderState.PLANNED, millis))
        } else {
            recordSkipped(task, result)
        }
        return result
    }

    fun rescheduleLocationFallbacks(tasks: Collection<Task>) {
        tasks.filter { it.contextReminderPolicy.locationFallbackAt != null }.forEach(::scheduleNotification)
    }

    fun hasOneTimeReminder(task: Task): Boolean = reminderStore.pending(task) != null

    fun rescheduleTasks(tasks: Collection<Task>) {
        tasks.forEach { scheduleNotification(it) }
    }

    fun scheduleAtMillis(
        taskId: Long,
        taskItem: String,
        description: String,
        triggerMillis: Long,
        reminderIndex: Int,
        contextEventMillis: Long = 0L,
    ): AlarmScheduleResult {
        if (!canDeliverTaskReminders(context)) return AlarmScheduleResult.SkippedNoPermission
        return scheduleAt(taskId, taskItem, description, triggerMillis, reminderIndex, contextEventMillis)
    }

    @Synchronized
    fun scheduleOneTimeReminder(task: Task, millis: Long): AlarmScheduleResult {
        if (HabitReminderRules.isPausedAt(task, millis)) return AlarmScheduleResult.Skipped
        when (task.oneTimeReminderRejection(millis, System.currentTimeMillis())) {
            TaskReminderReason.TASK_INACTIVE -> return AlarmScheduleResult.Skipped
            TaskReminderReason.PAST_TIME -> return AlarmScheduleResult.SkippedPastTime
            else -> Unit
        }
        val result = scheduleOneTimeAlarm(task, millis)
        if (result == AlarmScheduleResult.Scheduled) {
            reminderStore.record(task, TaskReminderStatus(TaskReminderState.SNOOZED, millis), pendingMillis = millis)
            cancelSlots(task.id, CONTEXT_DEFER_REMINDER_INDEX)
        }
        return result
    }

    suspend fun restoreOneTimeReminders(repository: TaskRepository) {
        for (id in reminderStore.pendingIds()) {
            val task = repository.getTaskById(id)
            synchronized(this) {
                val millis = task?.let(reminderStore::pending)
                if (task == null || !task.canSetOneTimeReminder() || millis == null ||
                    HabitReminderRules.isPausedAt(task, millis)
                ) {
                    reminderStore.removePending(id)
                } else {
                    val result = scheduleOneTimeAlarm(task, millis)
                    if (result == AlarmScheduleResult.Scheduled) {
                        reminderStore.record(task, TaskReminderStatus(TaskReminderState.SNOOZED, millis))
                    } else {
                        recordSkipped(task, result)
                        if (result == AlarmScheduleResult.SkippedPastTime) reminderStore.removePending(id)
                    }
                }
            }
        }
    }

    @Synchronized
    fun deliverOneTimeReminder(task: Task, expectedMillis: Long, deferredMillis: Long?, deliver: () -> Unit) {
        if (reminderStore.pending(task) != expectedMillis || System.currentTimeMillis() < expectedMillis) return
        if (deferredMillis != null && HabitReminderRules.isPausedAt(task, deferredMillis)) {
            reminderStore.removePending(task.id)
            return
        }
        if (deferredMillis != null) {
            val result = scheduleOneTimeAlarm(task, deferredMillis)
            if (result == AlarmScheduleResult.Scheduled) {
                reminderStore.record(
                    task,
                    TaskReminderStatus(TaskReminderState.SNOOZED, deferredMillis, TaskReminderReason.QUIET_HOURS),
                    pendingMillis = deferredMillis,
                )
                return
            }
            if (result != AlarmScheduleResult.SkippedPastTime) {
                reminderStore.removePending(task.id)
                recordSkipped(task, result)
                return
            }
        }
        reminderStore.removePending(task.id)
        deliver()
    }

    @Synchronized
    fun discardOneTimeReminder(task: Task, expectedMillis: Long) {
        if (reminderStore.pending(task) == expectedMillis) {
            reminderStore.removePending(task.id)
        }
    }

    private fun scheduleOneTimeAlarm(task: Task, millis: Long): AlarmScheduleResult =
        scheduleAtMillis(
            task.id,
            PrivateContentRules.externalTitle(task, context.getString(R.string.private_notification_title)),
            PrivateContentRules.externalDescription(task),
            millis,
            ONE_TIME_REMINDER_INDEX,
        )

    @Synchronized
    fun cancelNotification(taskId: Long) {
        reminderStore.removePending(taskId)
        cancelSlots(taskId, LOCATION_FALLBACK_REMINDER_INDEX)
    }

    private fun cancelSlots(taskId: Long, lastIndex: Int) {
        val notifications = NotificationManagerCompat.from(context)
        for (index in 0..lastIndex) {
            alarmManager.cancel(
                pendingIntentFor(
                    taskId = taskId,
                    taskItem = "",
                    description = "",
                    reminderIndex = index,
                ),
            )
            notifications.cancel(requestCodeFor(taskId, index))
        }
        notifications.cancel(geofenceNotificationId(taskId))
        notifications.cancel(wifiNotificationId(taskId))
        notifications.cancel(bluetoothNotificationId(taskId))
    }

    fun requestDisplay(task: Task, notify: () -> Unit): Boolean {
        if (!canDeliverTaskReminders(context)) {
            recordSkipped(task, AlarmScheduleResult.SkippedNoPermission)
            return false
        }
        return try {
            notify()
            reminderStore.record(task, TaskReminderStatus(TaskReminderState.DISPLAY_REQUESTED, System.currentTimeMillis()))
            true
        } catch (_: SecurityException) {
            recordSkipped(task, AlarmScheduleResult.SkippedNoPermission)
            false
        }
    }

    fun recordQuietHoursResult(task: Task, millis: Long, result: AlarmScheduleResult) {
        if (result == AlarmScheduleResult.Scheduled) {
            reminderStore.record(task, TaskReminderStatus(TaskReminderState.SNOOZED, millis, TaskReminderReason.QUIET_HOURS))
        } else if (result != AlarmScheduleResult.SkippedPastTime) {
            recordSkipped(task, result)
        }
    }

    private fun recordSkipped(task: Task, result: AlarmScheduleResult): AlarmScheduleResult {
        val reason = when (result) {
            AlarmScheduleResult.SkippedNoPermission -> TaskReminderReason.NOTIFICATIONS_DISABLED
            AlarmScheduleResult.SkippedPastTime -> TaskReminderReason.PAST_TIME
            else -> TaskReminderReason.TASK_INACTIVE
        }
        reminderStore.record(task, TaskReminderStatus(TaskReminderState.SKIPPED, System.currentTimeMillis(), reason))
        return result
    }

    fun clearAfterRestore(previousTaskIds: Collection<Long>) {
        cancelNotifications(previousTaskIds + reminderStore.pendingIds())
        reminderStore.clear()
    }

    fun cancelNotifications(taskIds: Collection<Long>) {
        taskIds.forEach(::cancelNotification)
    }

    private fun scheduleAt(
        taskId: Long,
        taskItem: String,
        description: String,
        triggerMillis: Long,
        reminderIndex: Int,
        contextEventMillis: Long = 0L,
    ): AlarmScheduleResult {
        if (!NotificationTriggerCalculator.isInFuture(triggerMillis, System.currentTimeMillis())) {
            return AlarmScheduleResult.SkippedPastTime
        }

        val pendingIntent = pendingIntentFor(taskId, taskItem, description, reminderIndex, triggerMillis, contextEventMillis)

        try {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent,
                )
            }
        } catch (_: SecurityException) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            } catch (_: SecurityException) {
                return AlarmScheduleResult.SkippedNoPermission
            }
        }
        return AlarmScheduleResult.Scheduled
    }

    private fun pendingIntentFor(
        taskId: Long,
        taskItem: String,
        description: String,
        reminderIndex: Int,
        triggerMillis: Long = 0L,
        contextEventMillis: Long = 0L,
    ): PendingIntent {
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            action = NotificationReceiver.ACTION_SHOW
            when (reminderIndex) {
                ONE_TIME_REMINDER_INDEX -> data = Uri.fromParts("lifeos-reminder", taskId.toString(), null)
                LOCATION_FALLBACK_REMINDER_INDEX ->
                    data = Uri.fromParts("lifeos-location-fallback", taskId.toString(), null)
            }
            putExtra(NotificationReceiver.EXTRA_TASK_ITEM, taskItem)
            putExtra(NotificationReceiver.EXTRA_TASK_DESCRIPTION, description)
            putExtra(NotificationReceiver.EXTRA_TASK_ID, taskId)
            putExtra(NotificationReceiver.EXTRA_REMINDER_INDEX, reminderIndex)
            putExtra(NotificationReceiver.EXTRA_TRIGGER_MILLIS, triggerMillis)
            putExtra(NotificationReceiver.EXTRA_CONTEXT_EVENT_MILLIS, contextEventMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(taskId, reminderIndex),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val DEFAULT_SNOOZE_MINUTES = 10

        /** Slot for quiet-hours deferral of geofence/Wi‑Fi context alerts (avoids clobbering timed reminders). */
        val CONTEXT_DEFER_REMINDER_INDEX: Int = ReminderOffsets.MAX_COUNT
        val ONE_TIME_REMINDER_INDEX: Int = CONTEXT_DEFER_REMINDER_INDEX + 1
        val LOCATION_FALLBACK_REMINDER_INDEX: Int = ONE_TIME_REMINDER_INDEX + 1

        private const val GEOFENCE_NOTIFICATION_BASE = 0x6E0F_0000L
        private const val WIFI_NOTIFICATION_BASE = 0x6E1F_0000L
        private const val BLUETOOTH_NOTIFICATION_BASE = 0x6E2F_0000L

        fun requestCodeFor(taskId: Long, reminderIndex: Int = 0): Int {
            if (reminderIndex <= 0) {
                return taskId.hashCode() and 0x7FFFFFFF
            }
            return ((taskId.hashCode() and 0x0FFFFFFF) xor ((reminderIndex + 1) * 31)) and 0x7FFFFFFF
        }

        fun geofenceNotificationId(taskId: Long): Int =
            (GEOFENCE_NOTIFICATION_BASE + taskId).toInt()

        fun wifiNotificationId(taskId: Long): Int =
            (WIFI_NOTIFICATION_BASE + taskId).toInt()

        fun bluetoothNotificationId(taskId: Long): Int =
            (BLUETOOTH_NOTIFICATION_BASE + taskId).toInt()
    }
}
