package com.example.lifeos.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.lifeos.MainActivity
import com.example.lifeos.R
import com.example.lifeos.data.preferences.AreaDigestQueue
import com.example.lifeos.domain.AreaDigestRules
import com.example.lifeos.domain.DailyDigestBriefing
import com.example.lifeos.domain.PrivateContentRules
import com.example.lifeos.domain.QuietHoursCalculator
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.model.canSetOneTimeReminder
import com.example.lifeos.domain.model.supportsHabitPause
import com.example.lifeos.domain.LocationFallbackRules
import com.example.lifeos.domain.HabitReminderRules
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.usecase.GetTodayHubUseCase
import com.example.lifeos.domain.usecase.ToggleTaskCompletionUseCase
import com.example.lifeos.widget.TodayTasksWidget
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class NotificationReceiver : BroadcastReceiver() {

    @Inject
    lateinit var alarmScheduler: TaskAlarmScheduler

    @Inject
    lateinit var taskNotificationCoordinator: TaskNotificationCoordinator

    @Inject
    lateinit var dailyDigestScheduler: DailyDigestScheduler

    @Inject
    lateinit var areaDigestQueue: AreaDigestQueue

    @Inject
    lateinit var contextDelivery: ContextReminderDelivery

    @Inject
    lateinit var categoryRepository: CategoryRepository

    @Inject
    lateinit var repository: TaskRepository

    @Inject
    lateinit var getTodayHubUseCase: GetTodayHubUseCase

    @Inject
    lateinit var toggleTaskCompletion: ToggleTaskCompletionUseCase

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var incrementRescheduleCount: com.example.lifeos.domain.usecase.IncrementRescheduleCountUseCase

    @Inject
    lateinit var rescheduleTaskDate: com.example.lifeos.domain.usecase.RescheduleTaskDateUseCase

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0)
        val reminderIndex = intent.getIntExtra(EXTRA_REMINDER_INDEX, 0).coerceAtLeast(0)

        when (intent.action) {
            ACTION_SNOOZE -> goAsyncWithCoroutine {
                val task = if (taskId > 0L) repository.getTaskById(taskId) else null
                if ((task == null) || task.isCompleted || task.isArchived) {
                    cancelTaskNotifications(context, taskId)
                    alarmScheduler.cancelNotification(taskId)
                    return@goAsyncWithCoroutine
                }
                val snoozeMinutes = intent.getIntExtra(
                    EXTRA_SNOOZE_MINUTES,
                    SNOOZE_ONE_HOUR_MINUTES,
                )
                val millis = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
                if (alarmScheduler.scheduleOneTimeReminder(task, millis) == AlarmScheduleResult.Scheduled) {
                    incrementRescheduleCount(taskId)
                }
            }

            ACTION_THIS_EVENING -> goAsyncWithCoroutine {
                val task = if (taskId > 0L) repository.getTaskById(taskId) else null
                if ((task == null) || task.isCompleted || task.isArchived) {
                    cancelTaskNotifications(context, taskId)
                    alarmScheduler.cancelNotification(taskId)
                    return@goAsyncWithCoroutine
                }
                cancelTaskNotifications(context, taskId)
                alarmScheduler.cancelNotification(taskId)
                val updated = rescheduleTaskDate.toThisEvening(taskId)
                if ((updated != null) && updated.hasNotification && !updated.isArchived) {
                    alarmScheduler.scheduleNotification(updated)
                }
                TodayTasksWidget.refreshAll(context.applicationContext)
            }

            ACTION_COMPLETE -> goAsyncWithCoroutine {
                // Keep subtasks in sync with in-app completion (ToggleTaskCompletionUseCase).
                val result = toggleTaskCompletion(taskId, isCompleted = true)
                if (result.isBlocked) {
                    // Do not cancel alarms when blocker prevents completion.
                    return@goAsyncWithCoroutine
                }
                if (result.isCompleted) {
                    taskNotificationCoordinator.syncAfterCompletion(result)
                    TodayTasksWidget.refreshAll(context.applicationContext)
                }
            }

            ACTION_TOMORROW -> goAsyncWithCoroutine {
                val task = if (taskId > 0L) repository.getTaskById(taskId) else null
                if ((task == null) || task.isCompleted || task.isArchived) {
                    cancelTaskNotifications(context, taskId)
                    alarmScheduler.cancelNotification(taskId)
                    return@goAsyncWithCoroutine
                }
                cancelTaskNotifications(context, taskId)
                alarmScheduler.cancelNotification(taskId)
                val tomorrow = LocalDate.now().plusDays(1)
                val updated = rescheduleTaskDate(taskId, tomorrow)
                if ((updated != null) && updated.hasNotification && !updated.isArchived) {
                    alarmScheduler.scheduleNotification(updated)
                }
                TodayTasksWidget.refreshAll(context.applicationContext)
            }

            ACTION_DAILY_DIGEST -> goAsyncWithCoroutine {
                areaDigestQueue.deliveryLock.withLock {
                    try {
                        val preferences = userPreferencesRepository.preferencesFlow.first()
                        if (!preferences.dailyDigestEnabled) return@withLock
                        val categories = if (preferences.dailyDigestCategoryIds.isEmpty()) {
                            emptyMap()
                        } else {
                            categoryRepository.getAllCategoriesSync()
                                .filter { it.id in preferences.dailyDigestCategoryIds }
                                .associate { it.id to it.name }
                        }
                        if (categories.isEmpty()) {
                            showDailyDigest(context)
                        } else {
                            showAreaDigest(context, preferences, categories)
                        }
                    } finally {
                        dailyDigestScheduler.sync(userPreferencesRepository.preferencesFlow.first())
                    }
                }
            }

            ACTION_SHOW -> goAsyncWithCoroutine {
                val task = if (taskId > 0L) repository.getTaskById(taskId) else null
                if ((task == null) || task.isCompleted || task.isArchived) {
                    cancelTaskNotifications(context, taskId)
                    return@goAsyncWithCoroutine
                }
                if (!task.canSetOneTimeReminder()) return@goAsyncWithCoroutine
                if (reminderIndex == TaskAlarmScheduler.CONTEXT_DEFER_REMINDER_INDEX) {
                    val eventMillis = intent.getLongExtra(EXTRA_CONTEXT_EVENT_MILLIS, 0L)
                    val title = PrivateNotificationCopy.title(context, task)
                    val body = PrivateNotificationCopy.contextBody(
                        context, task, ContextReminderBodies.whyLine(context, task),
                    )
                    contextDelivery.deliver(task, eventMillis, title, body) {
                        NotificationChannels.ensureTaskRemindersChannel(context)
                        showNotification(context, task, title, body, reminderIndex)
                    }
                    return@goAsyncWithCoroutine
                }
                val isLocationFallback = reminderIndex == TaskAlarmScheduler.LOCATION_FALLBACK_REMINDER_INDEX
                val originalFallbackMillis = intent.getLongExtra(EXTRA_CONTEXT_EVENT_MILLIS, 0L)
                if (isLocationFallback && !LocationFallbackRules.shouldDeliver(
                        task,
                        java.time.ZoneId.systemDefault(),
                        originalFallbackMillis,
                        GeofenceReminderScheduler.hasLocationPermission(context),
                    )
                ) return@goAsyncWithCoroutine
                val preferences = userPreferencesRepository.preferencesFlow.first()
                val now = System.currentTimeMillis()
                val oneTime = reminderIndex == TaskAlarmScheduler.ONE_TIME_REMINDER_INDEX
                val trigger = intent.getLongExtra(EXTRA_TRIGGER_MILLIS, now).takeIf { it > 0 } ?: now
                val original = originalFallbackMillis.takeIf { it > 0 } ?: trigger
                val pausedTrigger = if (oneTime) {
                    HabitReminderRules.isPausedAt(task, trigger)
                } else {
                    HabitReminderRules.suppressesTimedReminder(task, original)
                }
                if (pausedTrigger || HabitReminderRules.isPausedAt(task, now)) {
                    if (oneTime) alarmScheduler.discardOneTimeReminder(task, trigger)
                    return@goAsyncWithCoroutine
                }
                val deferredMillis = QuietHoursCalculator.deferIfNeeded(
                    nowEpochMilli = now,
                    preferences = preferences,
                )
                val privatePlaceholder = context.getString(R.string.private_notification_title)
                val safeTitle = PrivateContentRules.externalTitle(task, privatePlaceholder)
                val safeDescription = if (isLocationFallback && !task.isPrivate) {
                    context.getString(R.string.location_fallback_notification)
                } else {
                    PrivateContentRules.externalDescription(task)
                }
                val deliver = {
                    NotificationChannels.ensureTaskRemindersChannel(context)
                    showNotification(context, task, safeTitle, safeDescription, reminderIndex)
                }
                if (oneTime) {
                    areaDigestQueue.deliveryLock.withLock {
                        var deliveredSeparately = false
                        alarmScheduler.deliverOneTimeReminder(
                            task,
                            intent.getLongExtra(EXTRA_TRIGGER_MILLIS, 0L),
                            deferredMillis.takeIf { it > now },
                        ) {
                            deliver()
                            deliveredSeparately = true
                        }
                        if (deliveredSeparately && preferences.dailyDigestCategoryIds.isNotEmpty()) {
                            areaDigestQueue.discard(task.id)
                        }
                    }
                    return@goAsyncWithCoroutine
                }
                if (alarmScheduler.hasOneTimeReminder(task)) return@goAsyncWithCoroutine
                if (deferredMillis > now) {
                    if (HabitReminderRules.isPausedAt(task, deferredMillis)) return@goAsyncWithCoroutine
                    val scheduled = alarmScheduler.scheduleAtMillis(
                        taskId = taskId,
                        taskItem = safeTitle,
                        description = safeDescription,
                        triggerMillis = deferredMillis,
                        reminderIndex = reminderIndex,
                        contextEventMillis = if (task.supportsHabitPause) original else originalFallbackMillis,
                    )
                    alarmScheduler.recordQuietHoursResult(task, deferredMillis, scheduled)
                    if (scheduled != AlarmScheduleResult.SkippedPastTime) return@goAsyncWithCoroutine
                }
                if (reminderIndex < TaskAlarmScheduler.CONTEXT_DEFER_REMINDER_INDEX &&
                    AreaDigestRules.includes(task, preferences) &&
                    canDeliverAreaDigest(context)
                ) {
                    val queued = try {
                        areaDigestQueue.enqueue(task, if (task.supportsHabitPause) original else trigger)
                    } catch (_: IOException) {
                        false
                    }
                    if (queued) return@goAsyncWithCoroutine
                }
                deliver()
            }
        }
    }

    private suspend fun showAreaDigest(
        context: Context,
        preferences: UserPreferences,
        categories: Map<Long, String>,
    ) {
        if (!canDeliverAreaDigest(context)) return
        val pending = areaDigestQueue.pending()
        if (pending.isEmpty()) return
        val tasks = pending.filter { it.categoryId in categories }
            .groupBy { it.taskId }
            .mapNotNull { (taskId, entries) ->
                val task = repository.getTaskById(taskId) ?: return@mapNotNull null
                task.takeIf {
                    AreaDigestRules.includes(it, preferences) &&
                        !alarmScheduler.hasOneTimeReminder(it) &&
                        !HabitReminderRules.isPausedAt(it, System.currentTimeMillis()) &&
                        entries.any { entry ->
                            entry.matches(it) && !HabitReminderRules.suppressesTimedReminder(it, entry.triggerMillis)
                        }
                }
            }
        if (tasks.isEmpty()) {
            areaDigestQueue.acknowledge(pending)
            return
        }

        val placeholder = context.getString(R.string.private_digest_line)
        val groups = tasks.groupBy { it.categoryId }
        val body = categories.entries.mapNotNull { (id, name) ->
            val items = groups[id] ?: return@mapNotNull null
            val heading = context.getString(R.string.area_digest_category_count, name, items.size)
            val preview = items.take(5).joinToString("\n") { "• ${PrivateContentRules.externalTitle(it, placeholder)}" }
            val lines = if (items.size > 5) {
                context.getString(R.string.digest_body_more, preview, items.size - 5)
            } else {
                preview
            }
            "$heading\n$lines"
        }.joinToString("\n\n")
        val delivered = postDailyDigest(
            context = context,
            title = context.getString(R.string.area_digest_title),
            detail = context.getString(R.string.area_digest_count, tasks.size),
            body = body,
        )
        if (delivered) areaDigestQueue.acknowledge(pending)
    }

    private fun canDeliverAreaDigest(context: Context): Boolean {
        NotificationChannels.ensureDailyDigestChannel(context)
        val channel = context.getSystemService(NotificationManager::class.java)
            ?.getNotificationChannel(NotificationChannels.DAILY_DIGEST_ID)
        return NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    private suspend fun showDailyDigest(context: Context) {
        NotificationChannels.ensureDailyDigestChannel(context)
        val hub = getTodayHubUseCase.observe(LocalDate.now()).first()
        val briefing = DailyDigestBriefing.from(
            hub = hub,
            privatePlaceholder = context.getString(R.string.private_digest_line),
        )
        if (briefing.isEmpty) return

        val preview = briefing.lines.asSequence()
            .take(5)
            .joinToString(separator = "\n") { line -> "• $line" }
        val moreCount = (briefing.lines.size - 5).coerceAtLeast(0)
        val detail = context.getString(
            R.string.digest_title_detail,
            briefing.openTaskCount + briefing.openEventCount,
            briefing.pendingHabitCount,
            briefing.noteCount,
        )
        val body = buildString {
            append(detail)
            append('\n')
            append(
                if (moreCount > 0) {
                    context.getString(R.string.digest_body_more, preview, moreCount)
                } else {
                    preview
                },
            )
        }

        postDailyDigest(context, context.getString(R.string.digest_title, briefing.totalFocusCount), detail, body)
    }

    private fun postDailyDigest(context: Context, title: String, detail: String, body: String): Boolean {
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            DailyDigestScheduler.REQUEST_CODE,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.DAILY_DIGEST_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context)
                .notify(DailyDigestScheduler.NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun showNotification(
        context: Context,
        task: Task,
        taskItem: String,
        description: String,
        reminderIndex: Int,
    ): Boolean {
        val taskId = task.id
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, taskId)
        }

        val notifyId = TaskAlarmScheduler.requestCodeFor(taskId, reminderIndex)
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notifyId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun actionPending(
            action: String,
            salt: Int,
            extraMinutes: Int? = null,
        ): PendingIntent {
            val actionIntent = Intent(context, NotificationReceiver::class.java).apply {
                this.action = action
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_TASK_ITEM, taskItem)
                putExtra(EXTRA_TASK_DESCRIPTION, description)
                extraMinutes?.let { minutes -> putExtra(EXTRA_SNOOZE_MINUTES, minutes) }
            }
            return PendingIntent.getBroadcast(
                context,
                actionRequestCode(taskId, salt),
                actionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val oneHourPending = actionPending(
            action = ACTION_SNOOZE,
            salt = SNOOZE_REQUEST_SALT,
            extraMinutes = SNOOZE_ONE_HOUR_MINUTES,
        )
        val thisEveningPending = actionPending(
            action = ACTION_THIS_EVENING,
            salt = THIS_EVENING_REQUEST_SALT,
        )
        val tomorrowPending = actionPending(
            action = ACTION_TOMORROW,
            salt = TOMORROW_REQUEST_SALT,
        )
        val completePending = actionPending(
            action = ACTION_COMPLETE,
            salt = COMPLETE_REQUEST_SALT,
        )

        val body = if (description.isBlank()) {
            taskItem
        } else {
            "$taskItem\n$description"
        }

        val notification = NotificationCompat.Builder(context, NotificationChannels.TASK_REMINDERS_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(taskItem)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .addAction(
                0,
                context.getString(R.string.reminder_choose_time),
                customSnoozeIntent(context, taskId),
            )
            .addAction(0, context.getString(R.string.notification_snooze_one_hour), oneHourPending)
            .addAction(
                0,
                context.getString(R.string.notification_this_evening),
                thisEveningPending,
            )
            .addAction(
                0,
                context.getString(R.string.notification_tomorrow),
                tomorrowPending,
            )
            .addAction(
                0,
                context.getString(R.string.notification_complete),
                completePending,
            )
            .build()

        return alarmScheduler.requestDisplay(task) {
            NotificationManagerCompat.from(context).notify(notifyId, notification)
        }
    }

    private fun cancelTaskNotifications(context: Context, taskId: Long) {
        val manager = NotificationManagerCompat.from(context)
        for (index in 0..TaskAlarmScheduler.LOCATION_FALLBACK_REMINDER_INDEX) {
            manager.cancel(TaskAlarmScheduler.requestCodeFor(taskId, index))
        }
        manager.cancel(TaskAlarmScheduler.geofenceNotificationId(taskId))
        manager.cancel(TaskAlarmScheduler.wifiNotificationId(taskId))
        manager.cancel(TaskAlarmScheduler.bluetoothNotificationId(taskId))
    }

    companion object {
        const val ACTION_SHOW = "com.example.lifeos.action.SHOW_NOTIFICATION"
        const val ACTION_SNOOZE = "com.example.lifeos.action.SNOOZE_NOTIFICATION"
        const val ACTION_THIS_EVENING = "com.example.lifeos.action.THIS_EVENING_TASK"
        const val ACTION_COMPLETE = "com.example.lifeos.action.COMPLETE_TASK"
        const val ACTION_TOMORROW = "com.example.lifeos.action.TOMORROW_TASK"
        const val ACTION_DAILY_DIGEST = "com.example.lifeos.action.DAILY_DIGEST"
        const val EXTRA_TASK_ITEM = "TASK_ITEM"
        const val EXTRA_TASK_DESCRIPTION = "TASK_DESCRIPTION"
        const val EXTRA_TASK_ID = "TASK_ID"
        const val EXTRA_SNOOZE_MINUTES = "SNOOZE_MINUTES"
        const val EXTRA_REMINDER_INDEX = "REMINDER_INDEX"
        const val EXTRA_CONTEXT_EVENT_MILLIS = "extra_context_event_millis"
        const val EXTRA_TRIGGER_MILLIS = "TRIGGER_MILLIS"
        const val ACTION_CUSTOM_SNOOZE = "com.example.lifeos.action.CUSTOM_SNOOZE"

        internal fun customSnoozeIntent(context: Context, taskId: Long): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_CUSTOM_SNOOZE
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TASK_ID, taskId)
            }
            return PendingIntent.getActivity(
                context,
                TaskAlarmScheduler.requestCodeFor(taskId),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        const val SNOOZE_ONE_HOUR_MINUTES = 60
        /** XOR salt — toplama Int taşması üretmez. */
        private const val SNOOZE_REQUEST_SALT = 0x5A00_0E01
        private const val THIS_EVENING_REQUEST_SALT = 0x7E0E_E116
        private const val COMPLETE_REQUEST_SALT = 0x00C0_FFEE
        private const val TOMORROW_REQUEST_SALT = 0x70A0_EE01

        private fun actionRequestCode(taskId: Long, salt: Int): Int =
            (TaskAlarmScheduler.requestCodeFor(taskId) xor salt) and 0x7FFFFFFF
    }
}
