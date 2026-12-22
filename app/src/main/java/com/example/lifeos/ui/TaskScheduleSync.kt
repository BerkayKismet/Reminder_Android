package com.example.lifeos.ui

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.notification.AlarmScheduleResult
import com.example.lifeos.notification.DailyDigestScheduler
import com.example.lifeos.notification.GeofenceReminderScheduler
import com.example.lifeos.notification.TaskNotificationCoordinator
import com.example.lifeos.notification.TaskReminderStore
import com.example.lifeos.ui.location.ContextReminderSync
import com.example.lifeos.widget.WidgetRefresher
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Alarm, günlük özet, geofence ve widget yenilemesi.
 * ViewModel bu sınıfı koordine eder; AlarmManager API'sine inmez.
 */
class TaskScheduleSync @Inject constructor(
    private val taskRepository: TaskRepository,
    private val notifications: TaskNotificationCoordinator,
    private val widgetRefresher: WidgetRefresher,
    private val dailyDigestScheduler: DailyDigestScheduler,
    private val geofenceReminderScheduler: GeofenceReminderScheduler,
    private val contextReminderSync: ContextReminderSync,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderStore: TaskReminderStore,
) : TaskScheduleCommands {
    suspend fun refreshWidget() {
        widgetRefresher.refreshTodayTasks()
    }

    suspend fun syncDailyDigest() {
        dailyDigestScheduler.sync(userPreferencesRepository.preferencesFlow.first())
    }

    suspend fun syncGeofences() {
        contextReminderSync.sync()
    }

    suspend fun reschedulePending(from: LocalDate = LocalDate.now()) {
        notifications.reschedule(taskRepository.getSchedulableTasks(from.minusDays(2)))
        contextReminderSync.sync()
        notifications.restoreOneTimeReminders(taskRepository)
    }

    fun observeReminder(task: Task) = reminderStore.observe(task)

    fun scheduleOneTimeReminder(task: Task, millis: Long): AlarmScheduleResult =
        notifications.scheduleOneTimeReminder(task, millis)

    override fun reschedule(tasks: Collection<Task>) {
        notifications.reschedule(tasks)
    }

    override fun scheduleAll(tasks: Collection<Task>): List<AlarmScheduleResult> =
        notifications.scheduleAll(tasks)

    override fun schedule(task: Task): AlarmScheduleResult = notifications.schedule(task)

    override fun cancel(taskId: Long) {
        notifications.cancel(taskId)
    }

    override fun cancelAll(taskIds: Collection<Long>) {
        notifications.cancelAll(taskIds)
    }

    override fun cancelGeofence(taskId: Long) {
        geofenceReminderScheduler.cancel(taskId)
    }

    override fun cancelGeofences(taskIds: Collection<Long>) {
        geofenceReminderScheduler.cancelAll(taskIds.toList())
    }

    override fun syncAfterCompletion(task: Task?, isCompleted: Boolean) {
        notifications.syncAfterCompletion(task, isCompleted)
        if (isCompleted && (task != null)) {
            geofenceReminderScheduler.cancel(task.id)
        }
    }

    override fun messageFor(
        results: List<AlarmScheduleResult>,
        success: TaskUserMessage,
    ): TaskUserMessage = taskScheduleUserMessage(results, success)
}
