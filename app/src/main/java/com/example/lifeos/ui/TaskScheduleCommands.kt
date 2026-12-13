package com.example.lifeos.ui

import com.example.lifeos.domain.model.Task
import com.example.lifeos.notification.AlarmScheduleResult

/**
 * TaskWrites'ın ihtiyaç duyduğu planlama yüzeyi.
 * Android AlarmManager detayını gizler; unit testte sahte uygulanabilir.
 */
interface TaskScheduleCommands {
    fun scheduleAll(tasks: Collection<Task>): List<AlarmScheduleResult>
    fun schedule(task: Task): AlarmScheduleResult
    fun cancel(taskId: Long)
    fun cancelAll(taskIds: Collection<Long>)
    fun cancelGeofence(taskId: Long)
    fun cancelGeofences(taskIds: Collection<Long>)
    fun syncAfterCompletion(task: Task?, isCompleted: Boolean)
    fun reschedule(tasks: Collection<Task>)
    fun messageFor(
        results: List<AlarmScheduleResult>,
        success: TaskUserMessage = TaskUserMessage.TaskAdded,
    ): TaskUserMessage
}

/** Alarm sonuçlarını kullanıcı mesajına çevirir (saf). */
fun taskScheduleUserMessage(
    results: List<AlarmScheduleResult>,
    success: TaskUserMessage = TaskUserMessage.TaskAdded,
): TaskUserMessage {
    if (results.any { it == AlarmScheduleResult.Scheduled }) {
        return success
    }
    if (results.any { it == AlarmScheduleResult.SkippedNoPermission }) {
        return TaskUserMessage.NotificationPermissionDenied
    }
    if (results.any { it == AlarmScheduleResult.SkippedPastTime }) {
        return TaskUserMessage.NotificationPastTime
    }
    return success
}
