package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.domain.WorkAvailability
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

class PlanTaskWorkUseCase @Inject constructor(private val tasks: TaskRepository) {
    suspend fun split(
        taskId: Long,
        start: LocalDate,
        count: Int,
        estimatedMinutes: Int,
        today: LocalDate,
    ): List<Task> = tasks.withTaskTransaction {
        val source = tasks.getTaskById(taskId) ?: return@withTaskTransaction emptyList()
        if (start < today || source.estimatedMinutes != estimatedMinutes || hasParts(taskId)) {
            return@withTaskTransaction emptyList()
        }
        val parts = TaskPlanningRules.split(source, start, count)
        parts.mapIndexed { index, part ->
            tasks.insertTask(
                Task(
                    title = "${source.title} (${index + 1}/${parts.size})",
                    date = part.date,
                    planTime = source.planTime,
                    categoryId = source.categoryId,
                    estimatedMinutes = part.minutes,
                    isPrivate = source.isPrivate,
                    projectId = source.projectId,
                    contextTag = source.contextTag,
                    tags = source.tags,
                    gtdStatus = source.gtdStatus,
                    blockedByTaskId = source.blockedByTaskId,
                    additionalPrerequisiteIds = source.additionalPrerequisiteIds,
                    scheduleZoneId = source.scheduleZoneId,
                    hasNotification = false,
                    manualOrder = tasks.nextManualOrder(part.date),
                    workPartSourceId = source.id,
                ),
            )
        }
    }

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
        availability: WorkAvailability = WorkAvailability(),
    ): PlanBlockMove? = tasks.withTaskTransaction {
        val task = tasks.getTaskById(taskId) ?: return@withTaskTransaction null
        val current = tasks.getAllTasks()
        val hasParts = current.any { TaskPlanningRules.activeWorkPartSourceId(it) == taskId }
        if (TaskPlanningRules.suggestion(task, hasParts) != TaskPlanningRules.Suggestion.CHANGE_TIME ||
            !TaskPlanningRules.canApplyAlternateSlot(task, slot, now, current, availability)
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
