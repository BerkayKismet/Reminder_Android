package com.example.lifeos.notification

import com.example.lifeos.domain.model.Task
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

    fun syncAfterCompletion(task: Task?, isCompleted: Boolean) {
        val resolved = task ?: return
        if (isCompleted) {
            cancel(resolved.id)
        } else if (resolved.hasNotification) {
            schedule(resolved)
        }
    }
}
