package com.example.lifeos.notification

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat

internal fun canDeliverTaskReminders(context: Context): Boolean {
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false

    val manager = context.getSystemService(NotificationManager::class.java)
    val channel = manager?.getNotificationChannel(NotificationChannels.TASK_REMINDERS_ID)
    return channel?.importance != NotificationManager.IMPORTANCE_NONE
}
