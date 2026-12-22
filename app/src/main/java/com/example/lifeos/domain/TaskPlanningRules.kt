package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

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

    fun alternateSlot(
        task: Task,
        now: LocalDateTime,
        tasks: List<Task>,
        availability: WorkAvailability,
    ): LocalDateTime? {
        if (availability.rules.isEmpty()) return alternateSlot(task, now)
        val deviceZone = ZoneId.systemDefault()
        val taskZone = task.scheduleZone(deviceZone)
        val deviceNow = now.inZone(taskZone, deviceZone)
        val original = TimeBlockPlanner.timedBlockStart(task, deviceZone)
        val firstDay = maxOf(deviceNow.toLocalDate(), original?.toLocalDate() ?: task.date ?: deviceNow.toLocalDate())
        val earliest = deviceNow.plusMinutes(5).withSecond(0).withNano(0)
        val duration = task.plannedDurationMinutes().toLong()
        for (offset in 0L..6L) {
            val date = firstDay.plusDays(offset)
            for (interval in alternateIntervals(task, tasks, availability, date)) {
                var start = maxOf(interval.start, earliest)
                if (start == original) start = start.plusMinutes(1)
                if (start.plusMinutes(duration) <= interval.end) return start.inZone(deviceZone, taskZone)
            }
        }
        return null
    }

    fun canApplyAlternateSlot(
        task: Task,
        slot: LocalDateTime,
        now: LocalDateTime,
        tasks: List<Task>,
        availability: WorkAvailability,
    ): Boolean {
        if (availability.rules.isEmpty()) return slot == alternateSlot(task, now)
        val deviceZone = ZoneId.systemDefault()
        val taskZone = task.scheduleZone(deviceZone)
        val deviceSlot = slot.inZone(taskZone, deviceZone)
        val date = deviceSlot.toLocalDate()
        val today = now.inZone(taskZone, deviceZone).toLocalDate()
        val original = TimeBlockPlanner.timedBlockStart(task, deviceZone)
        val firstDay = maxOf(today, original?.toLocalDate() ?: task.date ?: today)
        if (slot <= now || date < firstDay || date > firstDay.plusDays(6) ||
            (slot.toLocalDate() == task.date && slot.toLocalTime() == task.planTime)
        ) return false
        val end = deviceSlot.plusMinutes(task.plannedDurationMinutes().toLong())
        return alternateIntervals(task, tasks, availability, date).any {
            deviceSlot >= it.start && end <= it.end
        }
    }

    private fun LocalDateTime.inZone(from: ZoneId, to: ZoneId): LocalDateTime =
        atZone(from).withZoneSameInstant(to).toLocalDateTime()

    private fun alternateIntervals(
        task: Task,
        tasks: List<Task>,
        availability: WorkAvailability,
        date: LocalDate,
    ): List<PlanInterval> = PlanAvailabilityFinder.forDay(
        tasks.filterNot { it.id == task.id }, date, task.plannedDurationMinutes(), 0, 0, availability,
    ).availableIntervals.mapNotNull { interval ->
        if (availability.windowsOn(date) != null) return@mapNotNull interval
        val start = maxOf(interval.start, date.atTime(9, 0))
        val end = minOf(interval.end, date.atTime(21, 0))
        if (start < end) PlanInterval(start, end) else null
    }

    fun alternateSlot(task: Task, now: LocalDateTime): LocalDateTime {
        val start = maxOf(now.toLocalDate(), task.date ?: now.toLocalDate())
        val originalTime = task.planTime ?: task.notificationTime
        val time = if (originalTime.hour < 14) LocalTime.of(19, 0) else LocalTime.of(9, 0)
        val slot = start.atTime(time)
        return if (slot.isAfter(now)) slot else slot.plusDays(1)
    }
}
