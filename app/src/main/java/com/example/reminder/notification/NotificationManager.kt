package com.example.reminder.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.reminder.data.RepeatType
import com.example.reminder.data.Task
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class NotificationManager(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleNotification(task: Task, notificationTime: LocalTime) {
        if (!hasNotificationPermission()) return

        val dateTime = LocalDateTime.of(task.date, notificationTime)
        val timeInMillis = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        if (timeInMillis <= System.currentTimeMillis()) return

        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("TASK_ITEM", task.taskItem)
            putExtra("TASK_ID", task.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            task.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                timeInMillis,
                pendingIntent
            )
        } catch (e: SecurityException) {
            // Exact alarm izni yok
        }
    }

    fun scheduleRepeatingNotification(task: Task, notificationTime: LocalTime) {
        if (!task.isRepeating || !hasNotificationPermission()) return

        repeat(30) { index ->
            val nextDate = when (task.repeatType) {
                RepeatType.DAILY -> task.date.plusDays((index * task.repeatInterval).toLong())
                RepeatType.WEEKLY -> task.date.plusWeeks(index.toLong())
                RepeatType.MONTHLY -> task.date.plusMonths(index.toLong())
                RepeatType.YEARLY -> task.date.plusYears(index.toLong())
                RepeatType.CUSTOM -> task.date.plusDays((index * task.repeatInterval).toLong())
                RepeatType.NONE -> return
            }

            val dateTime = LocalDateTime.of(nextDate, notificationTime)
            val timeInMillis = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            if (timeInMillis <= System.currentTimeMillis()) return@repeat

            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("TASK_ITEM", task.taskItem)
                putExtra("TASK_ID", task.id + index)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                (task.id + index).toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    timeInMillis,
                    pendingIntent
                )
            } catch (e: SecurityException) {
                return
            }
        }
    }

    fun cancelNotification(taskId: Long) {
        val intent = Intent(context, NotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)

        repeat(30) { index ->
            val repeatingIntent = Intent(context, NotificationReceiver::class.java)
            val repeatingPendingIntent = PendingIntent.getBroadcast(
                context,
                (taskId + index).toInt(),
                repeatingIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(repeatingPendingIntent)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canScheduleExactAlarms(): Boolean {
        return alarmManager.canScheduleExactAlarms()
    }
}
