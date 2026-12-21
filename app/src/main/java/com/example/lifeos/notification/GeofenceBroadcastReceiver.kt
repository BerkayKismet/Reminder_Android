package com.example.lifeos.notification

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.lifeos.MainActivity
import com.example.lifeos.R
import com.example.lifeos.domain.QuietHoursCalculator
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first

@AndroidEntryPoint
class GeofenceBroadcastReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: TaskRepository

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var alarmScheduler: TaskAlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_GEOFENCE_EVENT) return
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return

        goAsyncWithCoroutine {
            val preferences = userPreferencesRepository.preferencesFlow.first()
            if (!preferences.locationRemindersEnabled) return@goAsyncWithCoroutine
            if (preferences.awayModeEnabled) return@goAsyncWithCoroutine

            val now = System.currentTimeMillis()
            val deferredMillis = QuietHoursCalculator.deferIfNeeded(
                nowEpochMilli = now,
                preferences = preferences,
            )
            val deferToQuietHoursEnd = deferredMillis > (now + 1_000L)

            val transition = event.geofenceTransition
            val triggeringIds = event.triggeringGeofences.orEmpty().map { it.requestId }
            for (requestId in triggeringIds) {
                val taskId = requestId.removePrefix("reminder_geofence_").toLongOrNull()
                    ?: intent.getLongExtra(EXTRA_TASK_ID, 0L).takeIf { it > 0L }
                    ?: continue
                val task = repository.getTaskById(taskId) ?: continue
                if (!task.hasLocationContextTrigger || task.isCompleted || task.isArchived) continue

                val expected = when (task.contextTrigger) {
                    ContextTriggerType.ARRIVE -> Geofence.GEOFENCE_TRANSITION_ENTER
                    ContextTriggerType.EXIT -> Geofence.GEOFENCE_TRANSITION_EXIT
                    else -> continue
                }
                if (transition != expected || alarmScheduler.hasOneTimeReminder(task)) continue

                // BroadcastReceiver goAsync must not sleep for quiet-hours; reschedule instead.
                if (deferToQuietHoursEnd) {
                    val result = alarmScheduler.scheduleAtMillis(
                        taskId = taskId,
                        taskItem = PrivateNotificationCopy.title(context, task),
                        description = PrivateNotificationCopy.contextBody(
                            context = context,
                            task = task,
                            publicBody = ContextReminderBodies.whyLine(context, task),
                        ),
                        triggerMillis = deferredMillis,
                        reminderIndex = TaskAlarmScheduler.CONTEXT_DEFER_REMINDER_INDEX,
                    )
                    alarmScheduler.recordQuietHoursResult(task, deferredMillis, result)
                    continue
                }

                showContextNotification(context, task)
            }
        }
    }

    private fun showContextNotification(
        context: Context,
        task: Task,
    ) {
        NotificationChannels.ensureTaskRemindersChannel(context)
        val taskId = task.id
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationReceiver.EXTRA_TASK_ID, taskId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            TaskAlarmScheduler.geofenceNotificationId(taskId),
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = PrivateNotificationCopy.title(context, task)
        val body = PrivateNotificationCopy.contextBody(
            context = context,
            task = task,
            publicBody = ContextReminderBodies.whyLine(context, task),
        )

        val notification = NotificationCompat.Builder(context, NotificationChannels.TASK_REMINDERS_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .addAction(
                0,
                context.getString(R.string.reminder_choose_time),
                NotificationReceiver.customSnoozeIntent(context, taskId),
            )
            .build()

        alarmScheduler.requestDisplay(task) {
            NotificationManagerCompat.from(context).notify(
                TaskAlarmScheduler.geofenceNotificationId(taskId),
                notification,
            )
        }
    }

    companion object {
        const val ACTION_GEOFENCE_EVENT = "com.example.lifeos.action.GEOFENCE_EVENT"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
