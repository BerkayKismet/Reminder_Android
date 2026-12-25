package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object TaskPlanningRules {
    private const val MIN_POSTPONEMENTS = 2

    enum class Suggestion { CHANGE_TIME }

    fun canPlan(task: Task): Boolean = task.kind == LifeItemKind.TASK &&
        !task.isCompleted && !task.isArchived && !task.isSkipped && !task.isInTrash &&
        !task.isRepeating && task.seriesId == null && task.workPartSourceId == null

    internal fun workPartSourceIds(tasks: Collection<Task>): Set<Long> =
        tasks.mapNotNullTo(mutableSetOf(), ::activeWorkPartSourceId)

    // Completed parts still represent the source estimate.
    internal fun activeWorkPartSourceId(task: Task): Long? =
        task.workPartSourceId?.takeUnless { task.isInTrash || task.isArchived || task.isSkipped }

    fun suggestion(task: Task, hasParts: Boolean): Suggestion? {
        if (!canPlan(task) || task.rescheduleCount < MIN_POSTPONEMENTS || hasParts) return null
        return Suggestion.CHANGE_TIME.takeUnless { it.name in mutedSuggestions(task) }
    }

    fun mutedSuggestions(task: Task): List<String> =
        task.mutedPlanningSuggestion?.split(',').orEmpty()

    fun alternateSlot(task: Task, now: LocalDateTime): LocalDateTime {
        val start = maxOf(now.toLocalDate(), task.date ?: now.toLocalDate())
        val originalTime = task.planTime ?: task.notificationTime
        val time = if (originalTime.hour < 14) LocalTime.of(19, 0) else LocalTime.of(9, 0)
        val slot = start.atTime(time)
        return if (slot.isAfter(now)) slot else slot.plusDays(1)
    }
}
