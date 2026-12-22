package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object TaskPlanningRules {
    const val MIN_PARTS = 2
    const val MAX_PARTS = 7
    private const val MIN_LONG_TASK_MINUTES = 60
    private const val MIN_POSTPONEMENTS = 2

    enum class Suggestion { SPLIT, CHANGE_TIME }

    data class Part(val date: LocalDate, val minutes: Int)

    fun canPlan(task: Task): Boolean = task.kind == LifeItemKind.TASK &&
        !task.isCompleted && !task.isArchived && !task.isSkipped && !task.isInTrash &&
        !task.isRepeating && task.seriesId == null && task.workPartSourceId == null

    internal fun workPartSourceIds(tasks: Collection<Task>): Set<Long> =
        tasks.mapNotNullTo(mutableSetOf(), ::activeWorkPartSourceId)

    // Completed parts still represent the source estimate.
    internal fun activeWorkPartSourceId(task: Task): Long? =
        task.workPartSourceId?.takeUnless { task.isInTrash || task.isArchived || task.isSkipped }

    fun canSplit(task: Task): Boolean =
        canPlan(task) && (task.estimatedMinutes ?: 0) >= MIN_LONG_TASK_MINUTES

    fun suggestion(task: Task, hasParts: Boolean): Suggestion? {
        if (!canPlan(task) || task.rescheduleCount < MIN_POSTPONEMENTS || hasParts) return null
        val suggestion = if (canSplit(task)) Suggestion.SPLIT else Suggestion.CHANGE_TIME
        return suggestion.takeUnless { it.name in mutedSuggestions(task) }
    }

    fun mutedSuggestions(task: Task): List<String> =
        task.mutedPlanningSuggestion?.split(',').orEmpty()

    fun split(task: Task, start: LocalDate, count: Int): List<Part> {
        if (!canSplit(task) || count !in MIN_PARTS..MAX_PARTS) return emptyList()
        val total = task.estimatedMinutes ?: return emptyList()
        return List(count) { index ->
            Part(start.plusDays(index.toLong()), total / count + if (index < total % count) 1 else 0)
        }
    }

    fun alternateSlot(task: Task, now: LocalDateTime): LocalDateTime {
        val start = maxOf(now.toLocalDate(), task.date ?: now.toLocalDate())
        val originalTime = task.planTime ?: task.notificationTime
        val time = if (originalTime.hour < 14) LocalTime.of(19, 0) else LocalTime.of(9, 0)
        val slot = start.atTime(time)
        return if (slot.isAfter(now)) slot else slot.plusDays(1)
    }
}
