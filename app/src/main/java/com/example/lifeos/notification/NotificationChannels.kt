package com.example.lifeos.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.example.lifeos.R

object NotificationChannels {
    const val TASK_REMINDERS_ID = "task_reminders"
    const val DAILY_DIGEST_ID = "daily_digest"

    fun ensureTaskRemindersChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            TASK_REMINDERS_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun ensureDailyDigestChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            DAILY_DIGEST_ID,
            context.getString(R.string.digest_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.digest_channel_description)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }
}
