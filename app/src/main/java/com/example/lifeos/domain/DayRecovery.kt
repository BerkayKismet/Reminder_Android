package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class DayRecoveryReason { PINNED, PREREQUISITE, DEADLINE, NO_SPACE }

data class DayRecoveryCandidate(
    val task: Task,
    val conflicts: List<Task>,
    val prerequisites: List<Task>,
    val pinned: Boolean,
)

data class DayRecoveryPreview(
    val date: LocalDate,
    val generatedAt: LocalDateTime,
    val zone: ZoneId,
    val selectedIds: Set<Long>,
    val dailyCapacityMinutes: Int,
    val workAvailability: WorkAvailability,
    val candidates: List<DayRecoveryCandidate>,
    val gaps: List<PlanInterval>,
    val placements: List<WeeklyPlacement>,
    val unplaced: Map<Long, DayRecoveryReason>,
)

object DayRecoveryPlanner {
    fun preview(
        tasks: List<Task>,
        date: LocalDate,
        selectedIds: Set<Long>,
        pinnedIds: Set<Long>,
        now: LocalDateTime,
        dailyCapacityMinutes: Int,
        workAvailability: WorkAvailability,
    ): DayRecoveryPreview {
        val zone = ZoneId.systemDefault()
        val buffered = now.plusMinutes(5)
        val minute = buffered.truncatedTo(ChronoUnit.MINUTES)
        val earliest = if (minute == buffered) minute else minute.plusMinutes(1)
        val day = PlanAvailabilityFinder.forDay(tasks, date, 1, 0, 0, workAvailability)
        val overlaps = mutableMapOf<Task, MutableSet<Task>>()
        for ((first, second) in day.conflicts) {
            overlaps.getOrPut(first) { linkedSetOf() }.add(second)
            overlaps.getOrPut(second) { linkedSetOf() }.add(first)
        }
        val prerequisites = TodayFocusRules.openPrerequisites(overlaps.keys.toList(), tasks)
        val candidates = overlaps.keys.filter {
            date >= now.toLocalDate() && it.kind == LifeItemKind.TASK && !it.isRepeating && it.seriesId == null &&
                TimeBlockPlanner.timedBlockStart(it)?.toLocalDate() == date
        }.sortedWith(
            compareBy<Task> { deadlineBoundary(it, zone) ?: LocalDateTime.MAX }
                .thenBy { TimeBlockPlanner.timedBlockStart(it) }
                .thenBy { it.id },
        ).map {
            DayRecoveryCandidate(it, overlaps.getValue(it).sortedBy(Task::id), prerequisites[it.id].orEmpty(), it.id in pinnedIds)
        }

        val splitSources = TaskPlanningRules.workPartSourceIds(tasks)
        val schedule = tasks.filterNot { it.id in splitSources }.associateBy(Task::id).toMutableMap()
        val unplaced = mutableMapOf<Long, DayRecoveryReason>()
        val placements = buildList {
            for ((task, _, blockers, pinned) in candidates) {
                val reason = when {
                    pinned -> DayRecoveryReason.PINNED
                    blockers.isNotEmpty() -> DayRecoveryReason.PREREQUISITE
                    task.id !in selectedIds -> continue
                    else -> null
                }
                if (reason != null) {
                    unplaced[task.id] = reason
                    continue
                }
                val interval = findSlot(
                    schedule.values.filterNot { it.id == task.id }, task,
                    date, earliest, dailyCapacityMinutes, workAvailability, zone,
                )
                if (interval == null) {
                    unplaced[task.id] = if (task.deadlineDate == null) DayRecoveryReason.NO_SPACE else DayRecoveryReason.DEADLINE
                } else if (TimeBlockPlanner.timedBlockStart(task, zone) != interval.start) {
                    add(WeeklyPlacement(task, interval))
                    schedule[task.id] = move(task, interval, zone)
                }
            }
        }
        val gaps = clipGaps(day.availableIntervals, date, earliest, workAvailability)
        return DayRecoveryPreview(
            date, now, zone, selectedIds, dailyCapacityMinutes, workAvailability, candidates, gaps, placements, unplaced,
        )
    }

    fun confirmedUpdates(
        tasks: List<Task>,
        preview: DayRecoveryPreview,
        pinnedIds: Set<Long>,
        now: LocalDateTime,
        workAvailability: WorkAvailability,
    ): List<Task>? {
        if (preview.placements.isEmpty() || preview.date < now.toLocalDate() ||
            preview.zone != ZoneId.systemDefault() || preview.workAvailability != workAvailability ||
            preview.placements.any { it.interval.start <= now }
        ) return null

        // Keep the original time anchor so a still-valid proposal does not slide forward at each minute.
        val current = this.preview(
            tasks, preview.date, preview.selectedIds, pinnedIds, preview.generatedAt,
            preview.dailyCapacityMinutes, workAvailability,
        )
        if (current != preview) return null
        return current.placements.map { (task, interval) -> move(task, interval, current.zone) }
    }

    private fun findSlot(
        others: List<Task>,
        task: Task,
        date: LocalDate,
        earliest: LocalDateTime,
        capacityMinutes: Int,
        availability: WorkAvailability,
        zone: ZoneId,
    ): PlanInterval? {
        val deadline = deadlineBoundary(task, zone)
        val lastDay = deadline?.minusNanos(1)?.toLocalDate() ?: date.plusDays(6)
        val minutes = task.plannedDurationMinutes().toLong()
        val firstDay = maxOf(date, earliest.toLocalDate())
        fun fitsWindow(windows: List<WorkWindow>?): Boolean =
            windows?.any { it.minutes >= minutes } ?: (minutes <= minOf(capacityMinutes, 12 * 60))

        val regularDayFits = DayOfWeek.values().any {
            fitsWindow(availability.rules[WorkDay.Weekly(it)])
        }
        val days = if (regularDayFits) {
            generateSequence(firstDay) { it.plusDays(1) }.takeWhile { it <= lastDay }
        } else {
            availability.rules.entries.mapNotNull { (key, windows) ->
                (key as? WorkDay.Exception)?.date?.takeIf { it in firstDay..lastDay && fitsWindow(windows) }
            }.sorted().asSequence()
        }
        val capacityTasks = others.map {
            val dateInPlan = TimeBlockPlanner.timedBlockStart(it, zone)?.toLocalDate() ?: it.date
            if (dateInPlan == it.date) it else it.copy(date = dateInPlan)
        }
        for (day in days) {
            val capacity = DailyCapacityCalculator.forDay(capacityTasks, day, availability.capacityOn(day, capacityMinutes))
            val used = capacity.plannedMinutes + capacity.unknownDurationCount.toLong() * DEFAULT_TASK_DURATION_MINUTES
            if (minutes <= capacity.availableMinutes - used) {
                val gaps = PlanAvailabilityFinder.forDay(others, day, minutes.toInt(), 0, 0, availability)
                for (gap in clipGaps(gaps.availableIntervals, day, earliest, availability)) {
                    val start = gap.start.truncatedTo(ChronoUnit.MINUTES).let {
                        if (it == gap.start) it else it.plusMinutes(1)
                    }
                    val end = start.plusMinutes(minutes)
                    if (end > gap.end || (deadline != null && end > deadline)) continue
                    val interval = PlanInterval(start, end)
                    if (TimeBlockPlanner.timedBlockStart(move(task, interval, zone), zone) == start) return interval
                }
            }
        }
        return null
    }

    private fun clipGaps(
        gaps: List<PlanInterval>,
        day: LocalDate,
        earliest: LocalDateTime,
        availability: WorkAvailability,
    ): List<PlanInterval> {
        val usesDefault = availability.windowsOn(day) == null
        val from = if (usesDefault) maxOf(earliest, day.atTime(9, 0)) else earliest
        val until = if (usesDefault) day.atTime(21, 0) else day.plusDays(1).atStartOfDay()
        return gaps.mapNotNull {
            val start = maxOf(it.start, from)
            val end = minOf(it.end, until)
            if (start < end) PlanInterval(start, end) else null
        }
    }

    private fun deadlineBoundary(task: Task, zone: ZoneId): LocalDateTime? =
        task.deadlineDate?.plusDays(1)?.atTime(LocalTime.MIDNIGHT)?.atZone(task.scheduleZone(zone))
            ?.withZoneSameInstant(zone)?.toLocalDateTime()

    private fun move(task: Task, interval: PlanInterval, zone: ZoneId): Task {
        val target = interval.start.atZone(zone).withZoneSameInstant(task.scheduleZone(zone))
        return task.movedToPlanSlot(target.toLocalDate(), target.toLocalTime())
    }
}
