package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDateTime
import javax.inject.Inject

class PlanTaskWorkUseCase @Inject constructor(private val tasks: TaskRepository) {
    suspend fun mute(taskId: Long, suggestion: TaskPlanningRules.Suggestion): Boolean =
        tasks.withTaskTransaction {
            val task = tasks.getTaskById(taskId) ?: return@withTaskTransaction false
            val muted = TaskPlanningRules.mutedSuggestions(task)
            if (suggestion.name in muted) return@withTaskTransaction true
            if (TaskPlanningRules.suggestion(task, hasParts(taskId)) != suggestion) {
                return@withTaskTransaction false
            }
            tasks.updateTask(task.copy(mutedPlanningSuggestion = (muted + suggestion.name).joinToString(",")))
            true
        }

    suspend fun applyAlternateSlot(
        taskId: Long,
        slot: LocalDateTime,
        now: LocalDateTime,
    ): PlanBlockMove? = tasks.withTaskTransaction {
        val task = tasks.getTaskById(taskId) ?: return@withTaskTransaction null
        if (TaskPlanningRules.suggestion(task, hasParts(taskId)) != TaskPlanningRules.Suggestion.CHANGE_TIME ||
            slot != TaskPlanningRules.alternateSlot(task, now)
        ) return@withTaskTransaction null

        val time = slot.toLocalTime()
        val updated = task.copy(
            date = slot.toLocalDate(),
            planTime = time,
            notificationTime = if (task.planTime == null || task.notificationTime == task.planTime) {
                time
            } else {
                task.notificationTime
            },
            rescheduleCount = task.rescheduleCount + 1,
        )
        tasks.updateTask(updated)
        PlanBlockMove(before = task, after = updated)
    }

    private suspend fun hasParts(taskId: Long): Boolean =
        tasks.getAllTasks().any { TaskPlanningRules.activeWorkPartSourceId(it) == taskId }
}
