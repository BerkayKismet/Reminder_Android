package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalDateTime

data class PlanInterval(val start: LocalDateTime, val end: LocalDateTime)

data class PlanConflict(val first: Task, val second: Task, val overlap: PlanInterval)

data class PlanAvailability(
    val conflicts: List<PlanConflict>,
    val availableIntervals: List<PlanInterval>,
)

object PlanAvailabilityFinder {
    private data class Occupied(val task: Task, val interval: PlanInterval)

    fun forDay(
        tasks: List<Task>,
        date: LocalDate,
        durationMinutes: Int,
        preparationMinutes: Int,
        travelMinutes: Int,
        workAvailability: WorkAvailability = WorkAvailability(),
    ): PlanAvailability {
        require(durationMinutes > 0 && preparationMinutes >= 0 && travelMinutes >= 0)
        val dayStart = date.atStartOfDay()
        val dayEnd = dayStart.plusDays(1)
        val active = activeBlocks(tasks)
        val allDay = TimeBlockPlanner.allDayEventsForDay(active, date)
            .map { Occupied(it, PlanInterval(dayStart, dayEnd)) }
        val timed = active.mapNotNull { task ->
            val start = TimeBlockPlanner.timedBlockStart(task) ?: return@mapNotNull null
            val bufferedStart = maxOf(dayStart, start.minusMinutes(preparationMinutes.toLong()))
            val bufferedEnd = minOf(
                dayEnd,
                start.plusMinutes(task.plannedDurationMinutes().toLong() + travelMinutes),
            )
            if (bufferedStart < bufferedEnd) {
                Occupied(task, PlanInterval(bufferedStart, bufferedEnd))
            } else {
                null
            }
        }
        val occupied = (allDay + timed).sortedBy { it.interval.start }
        val conflicts = buildList {
            for ((index, first) in occupied.withIndex()) {
                for (next in index + 1 until occupied.size) {
                    val second = occupied[next]
                    if (second.interval.start >= first.interval.end) break
                    add(
                        PlanConflict(
                            first.task,
                            second.task,
                            PlanInterval(second.interval.start, minOf(first.interval.end, second.interval.end)),
                        ),
                    )
                }
            }
        }
        val available = buildList {
            fun addGap(from: LocalDateTime, until: LocalDateTime) {
                val start = from.plusMinutes(preparationMinutes.toLong())
                val end = until.minusMinutes(travelMinutes.toLong())
                if (start.plusMinutes(durationMinutes.toLong()) <= end) {
                    add(PlanInterval(start, end))
                }
            }

            val windows = workAvailability.windowsOn(date)?.map { it.on(date) }
                ?: listOf(PlanInterval(dayStart, dayEnd))
            for (window in windows) {
                var cursor = window.start
                for ((_, interval) in occupied) {
                    if (interval.start >= window.end) break
                    if (interval.end <= cursor) continue
                    if (cursor < interval.start) addGap(cursor, interval.start)
                    cursor = maxOf(cursor, interval.end)
                }
                if (cursor < window.end) addGap(cursor, window.end)
            }
        }
        return PlanAvailability(conflicts, available)
    }

    fun conflictsFor(proposed: Task, tasks: List<Task>): List<Task> {
        val start = TimeBlockPlanner.timedBlockStart(proposed) ?: return emptyList()
        val end = start.plusMinutes(proposed.plannedDurationMinutes().toLong())
        val active = activeBlocks(tasks.filterNot { it.id == proposed.id } + proposed)
        if (active.none { it.id == proposed.id }) return emptyList()
        return active.filter { other ->
            other.id != proposed.id && overlaps(other, start, end)
        }
    }

    private fun overlaps(task: Task, start: LocalDateTime, end: LocalDateTime): Boolean {
        if (task.allDayEventDays != null) {
            val first = task.eventFirstDate() ?: return false
            val last = task.eventLastDate() ?: return false
            return first.atStartOfDay() < end && start < last.plusDays(1).atStartOfDay()
        }
        val otherStart = TimeBlockPlanner.timedBlockStart(task) ?: return false
        val otherEnd = otherStart.plusMinutes(task.plannedDurationMinutes().toLong())
        return otherStart < end && start < otherEnd
    }

    private fun activeBlocks(tasks: List<Task>): List<Task> {
        val splitSourceIds = TaskPlanningRules.workPartSourceIds(tasks)
        return tasks.filterNot {
            it.isCompleted || it.isArchived || it.isSkipped || it.isInTrash || it.id in splitSourceIds
        }
    }
}
