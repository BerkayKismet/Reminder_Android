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
    ): PlanAvailability {
        require(durationMinutes > 0 && preparationMinutes >= 0 && travelMinutes >= 0)
        val dayStart = date.atStartOfDay()
        val dayEnd = dayStart.plusDays(1)
        val splitSourceIds = TaskPlanningRules.workPartSourceIds(tasks)
        val active = tasks.filterNot {
            it.isCompleted || it.isArchived || it.isSkipped || it.isInTrash || it.id in splitSourceIds
        }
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

            var cursor = dayStart
            for ((_, interval) in occupied) {
                if (cursor < interval.start) addGap(cursor, interval.start)
                cursor = maxOf(cursor, interval.end)
            }
            addGap(cursor, dayEnd)
        }
        return PlanAvailability(conflicts, available)
    }
}
