package com.example.lifeos.ui

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.ToggleCompletionResult

internal fun TaskScheduleCommands.syncCompletionResult(result: ToggleCompletionResult) {
    syncAfterCompletion(result.task, result.isCompleted)
    result.removedSuccessorId?.let(::cancel)
    result.successor?.takeIf { it.hasNotification }?.let(::schedule)
}

internal fun TaskScheduleCommands.resyncAfterReschedule(tasks: Collection<Task>) {
    tasks.forEach { task ->
        cancel(task.id)
        if (task.hasNotification && !task.isCompleted && !task.isArchived) {
            schedule(task)
        }
    }
}

internal fun taskDeletedOutcome(count: Int): TaskWriteOutcome = TaskWriteOutcome(
    message = TaskUserMessage.TaskDeleted(count),
    reloadDates = true,
    refreshStats = true,
    refreshWidget = true,
)
