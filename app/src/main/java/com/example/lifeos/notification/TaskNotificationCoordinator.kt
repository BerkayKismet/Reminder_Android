package com.example.lifeos.notification

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.usecase.ToggleCompletionResult
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralizes alarm schedule/cancel orchestration so UI state holders
 * do not call AlarmManager APIs directly (Google UI-layer guidance).
 */
@Singleton
class TaskNotificationCoordinator @Inject constructor(
    private val scheduler: TaskAlarmScheduler,
) {

    fun schedule(task: Task): AlarmScheduleResult = scheduler.scheduleNotification(task)

    fun scheduleAll(tasks: Collection<Task>): List<AlarmScheduleResult> =
        tasks.map(scheduler::scheduleNotification)

    fun cancel(taskId: Long) {
        scheduler.cancelNotification(taskId)
    }

    fun cancelAll(taskIds: Collection<Long>) {
        scheduler.cancelNotifications(taskIds)
    }

    fun reschedule(tasks: Collection<Task>) {
        scheduler.rescheduleTasks(tasks)
    }

    fun scheduleOneTimeReminder(task: Task, millis: Long): AlarmScheduleResult =
        scheduler.scheduleOneTimeReminder(task, millis)

    suspend fun restoreOneTimeReminders(repository: TaskRepository) =
        scheduler.restoreOneTimeReminders(repository)

    fun syncAfterCompletion(result: ToggleCompletionResult) {
        if (result.isBlocked || result.reopenConflict) return
        syncAfterCompletion(result.task, result.isCompleted)
        result.removedSuccessorId?.let(::cancel)
        result.successor?.takeIf { it.hasNotification }?.let(::schedule)
    }

    fun syncAfterCompletion(task: Task?, isCompleted: Boolean) {
        val resolved = task ?: return
        if (isCompleted) {
            cancel(resolved.id)
        } else if (resolved.hasNotification || resolved.contextReminderPolicy.locationFallbackAt != null) {
            schedule(resolved)
        }
    }
}
