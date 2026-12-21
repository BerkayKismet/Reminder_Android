package com.example.lifeos.domain.model

enum class TaskReminderState { PLANNED, DISPLAY_REQUESTED, SNOOZED, SKIPPED }

enum class TaskReminderReason { PAST_TIME, NOTIFICATIONS_DISABLED, QUIET_HOURS, TASK_INACTIVE }

data class TaskReminderStatus(
    val state: TaskReminderState,
    val timeMillis: Long,
    val reason: TaskReminderReason? = null,
)

fun Task.oneTimeReminderRejection(millis: Long, nowMillis: Long): TaskReminderReason? = when {
    !canSetOneTimeReminder() -> TaskReminderReason.TASK_INACTIVE
    millis <= nowMillis -> TaskReminderReason.PAST_TIME
    else -> null
}

fun Task.canSetOneTimeReminder(): Boolean =
    id > 0 && !isCompleted && !isArchived && !isInTrash && !isSkipped
