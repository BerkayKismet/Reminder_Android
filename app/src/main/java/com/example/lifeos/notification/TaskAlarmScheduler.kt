package com.example.lifeos.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.lifeos.R
import com.example.lifeos.domain.NotificationTriggerCalculator
import com.example.lifeos.domain.scheduleZone
import com.example.lifeos.domain.PrivateContentRules
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.domain.model.Task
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
) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleNotification(task: Task): AlarmScheduleResult {
        if (!UndatedInboxRules.canScheduleTimedAlarm(task)) {
            return AlarmScheduleResult.Skipped
        }
        val date = task.date ?: return AlarmScheduleResult.Skipped
        if (!hasNotificationPermission()) return AlarmScheduleResult.SkippedNoPermission

        cancelNotification(task.id)

        val offsets = ReminderOffsets.normalize(task.remindBeforeOffsets)
        var scheduledAny = false
        var sawPast = false

        val privatePlaceholder = context.getString(R.string.private_notification_title)
        val taskItem = PrivateContentRules.externalTitle(task, privatePlaceholder)
        val description = PrivateContentRules.externalDescription(task)
        offsets.forEachIndexed { index, minutes ->
            val triggerMillis = NotificationTriggerCalculator.toEpochMilli(
                date = date,
                notificationTime = task.notificationTime,
                remindBeforeMinutes = minutes,
                zoneId = task.scheduleZone(),
            )
            when (
                scheduleAt(
                    taskId = task.id,
                    taskItem = taskItem,
                    description = description,
                    triggerMillis = triggerMillis,
                    reminderIndex = index,
                )
            ) {
                AlarmScheduleResult.Scheduled -> scheduledAny = true
                AlarmScheduleResult.SkippedPastTime -> sawPast = true
                AlarmScheduleResult.SkippedNoPermission ->
                    return AlarmScheduleResult.SkippedNoPermission
                AlarmScheduleResult.Skipped -> Unit
            }
        }

        return when {
            scheduledAny -> AlarmScheduleResult.Scheduled
            sawPast -> AlarmScheduleResult.SkippedPastTime
            else -> AlarmScheduleResult.Skipped
        }
    }

    fun rescheduleTasks(tasks: Collection<Task>) {
        tasks.forEach { scheduleNotification(it) }
    }

    fun scheduleSnooze(
        taskId: Long,
        taskItem: String,
        description: String = "",
        minutes: Int = DEFAULT_SNOOZE_MINUTES,
    ): AlarmScheduleResult {
        if (!hasNotificationPermission()) return AlarmScheduleResult.SkippedNoPermission
        val safeMinutes = minutes.coerceAtLeast(1)
        val triggerMillis = System.currentTimeMillis() + (safeMinutes * 60_000L)
        // Single snooze slot after caller cancelled all timed offsets.
        return scheduleAt(taskId, taskItem, description, triggerMillis, reminderIndex = 0)
    }

    fun scheduleAtMillis(
        taskId: Long,
        taskItem: String,
        description: String,
        triggerMillis: Long,
        reminderIndex: Int,
    ): AlarmScheduleResult {
        if (!hasNotificationPermission()) return AlarmScheduleResult.SkippedNoPermission
        return scheduleAt(taskId, taskItem, description, triggerMillis, reminderIndex)
    }

    fun cancelNotification(taskId: Long) {
        val notifications = NotificationManagerCompat.from(context)
        for (index in 0..CONTEXT_DEFER_REMINDER_INDEX) {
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

    fun cancelNotifications(taskIds: Collection<Long>) {
        taskIds.forEach(::cancelNotification)
    }

    private fun scheduleAt(
        taskId: Long,
        taskItem: String,
        description: String,
        triggerMillis: Long,
        reminderIndex: Int,
    ): AlarmScheduleResult {
        if (!NotificationTriggerCalculator.isInFuture(triggerMillis, System.currentTimeMillis())) {
            return AlarmScheduleResult.SkippedPastTime
        }

        val pendingIntent = pendingIntentFor(taskId, taskItem, description, reminderIndex)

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
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent,
            )
        }
        return AlarmScheduleResult.Scheduled
    }

    private fun pendingIntentFor(
        taskId: Long,
        taskItem: String,
        description: String,
        reminderIndex: Int,
    ): PendingIntent {
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            action = NotificationReceiver.ACTION_SHOW
            putExtra(NotificationReceiver.EXTRA_TASK_ITEM, taskItem)
            putExtra(NotificationReceiver.EXTRA_TASK_DESCRIPTION, description)
            putExtra(NotificationReceiver.EXTRA_TASK_ID, taskId)
            putExtra(NotificationReceiver.EXTRA_REMINDER_INDEX, reminderIndex)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(taskId, reminderIndex),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun hasNotificationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        const val DEFAULT_SNOOZE_MINUTES = 10

        /** Slot for quiet-hours deferral of geofence/Wi‑Fi context alerts (avoids clobbering timed reminders). */
        val CONTEXT_DEFER_REMINDER_INDEX: Int = ReminderOffsets.MAX_COUNT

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
