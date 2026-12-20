package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

data class WeeklyPlacement(val task: Task, val interval: PlanInterval)

data class WeeklyDistribution(
    val placements: List<WeeklyPlacement>,
    val unplaced: List<Task>,
    val dailyCapacityMinutes: Int,
)

object WeeklyDistributionPlanner {
    fun canDistribute(task: Task, today: LocalDate): Boolean =
        task.kind == LifeItemKind.TASK && task.date?.isBefore(today) == true &&
            !task.isCompleted && !task.isArchived && !task.isSkipped && !task.isInTrash &&
            !task.isRepeating && task.seriesId == null

    fun preview(
        tasks: List<Task>,
        selectedIds: Set<Long>,
        now: LocalDateTime,
        dailyCapacityMinutes: Int = DailyCapacityCalculator.DEFAULT_AVAILABLE_MINUTES,
    ): WeeklyDistribution {
        val selected = tasks.filter { it.id in selectedIds }
        val slots = freeSlots(tasks, now, earliestStart = now.plusMinutes(5))
        val remaining = remainingCapacity(tasks, now.toLocalDate(), dailyCapacityMinutes)
        val placements = mutableListOf<WeeklyPlacement>()
        val unplaced = mutableListOf<Task>()
        for (task in selected) {
            val minutes = task.plannedDurationMinutes().toLong()
            val index = if (canDistribute(task, now.toLocalDate())) {
                slots.indexOfFirst {
                    it.start.plusMinutes(minutes) <= it.end &&
                        minutes <= remaining.getValue(it.start.toLocalDate())
                }
            } else {
                -1
            }
            if (index < 0) {
                unplaced += task
                continue
            }
            val slot = slots[index]
            val end = slot.start.plusMinutes(minutes)
            placements += WeeklyPlacement(task, PlanInterval(slot.start, end))
            slots[index] = PlanInterval(end, slot.end)
            val date = slot.start.toLocalDate()
            remaining[date] = remaining.getValue(date) - minutes
        }
        return WeeklyDistribution(placements.sortedBy { it.interval.start }, unplaced, dailyCapacityMinutes)
    }

    /** Revalidate the exact slots shown to the user before committing any change. */
    fun confirmedUpdates(
        tasks: List<Task>,
        preview: WeeklyDistribution,
        now: LocalDateTime,
    ): List<Task>? {
        val currentById = tasks.associateBy { it.id }
        val slots = freeSlots(tasks, now)
        val remaining = remainingCapacity(tasks, now.toLocalDate(), preview.dailyCapacityMinutes)
        val seen = mutableSetOf<Long>()
        return preview.placements.sortedBy { it.interval.start }.map { (task, interval) ->
            val current = currentById[task.id] ?: return null
            if (current != task || !seen.add(task.id) || !canDistribute(current, now.toLocalDate()) ||
                interval.end != interval.start.plusMinutes(current.plannedDurationMinutes().toLong())
            ) return null

            val index = slots.indexOfFirst { interval.start >= it.start && interval.end <= it.end }
            val date = interval.start.toLocalDate()
            val minutes = current.plannedDurationMinutes().toLong()
            if (index < 0 || minutes > remaining.getValue(date)) return null
            slots[index] = PlanInterval(interval.end, slots[index].end)
            remaining[date] = remaining.getValue(date) - minutes
            current.movedToPlanSlot(date, interval.start.toLocalTime())
        }
    }

    private fun remainingCapacity(
        tasks: List<Task>,
        today: LocalDate,
        availableMinutes: Int,
    ): MutableMap<LocalDate, Long> = (0L..6L).associate { offset ->
        val date = today.plusDays(offset)
        val capacity = DailyCapacityCalculator.forDay(tasks, date, availableMinutes)
        val unknownMinutes = capacity.unknownDurationCount.toLong() * DEFAULT_TASK_DURATION_MINUTES
        date to (capacity.availableMinutes - capacity.plannedMinutes - unknownMinutes).coerceAtLeast(0)
    }.toMutableMap()

    private fun freeSlots(
        tasks: List<Task>,
        now: LocalDateTime,
        earliestStart: LocalDateTime = now,
    ): MutableList<PlanInterval> {
        val nextMinute = earliestStart.truncatedTo(ChronoUnit.MINUTES).let {
            if (it == earliestStart) it else it.plusMinutes(1)
        }
        val today = now.toLocalDate()
        return (0L..6L).flatMap { offset ->
            val date = today.plusDays(offset)
            val earliest = maxOf(date.atTime(9, 0), nextMinute)
            val latest = date.atTime(21, 0)
            PlanAvailabilityFinder.forDay(tasks, date, 1, 0, 0).availableIntervals.mapNotNull {
                val start = maxOf(it.start, earliest)
                val end = minOf(it.end, latest)
                if (start < end) PlanInterval(start, end) else null
            }
        }.toMutableList()
    }
}

internal fun Task.movedToPlanSlot(date: LocalDate, time: LocalTime): Task = copy(
    date = date,
    planTime = time,
    notificationTime = if (notificationTime == planTime) time else notificationTime,
    rescheduleCount = rescheduleCount + 1,
)
