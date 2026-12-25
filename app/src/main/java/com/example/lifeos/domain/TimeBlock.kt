package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class TimeBlock(
    val task: Task,
    val start: LocalTime,
    val end: LocalTime,
    val minutes: Int,
) {
    val endsAtDayBoundary: Boolean get() = end == LocalTime.MIDNIGHT
}

object TimeBlockPlanner {
    private val timedKinds = setOf(LifeItemKind.TASK, LifeItemKind.EVENT, LifeItemKind.REMINDER)

    fun weekDates(anchor: LocalDate): List<LocalDate> {
        val monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return List(7) { monday.plusDays(it.toLong()) }
    }

    fun blocksForDay(tasks: List<Task>, date: LocalDate, deviceZone: ZoneId = ZoneId.systemDefault()): List<TimeBlock> {
        val dayStart = date.atStartOfDay()
        val nextDayStart = dayStart.plusDays(1)
        return tasks.mapNotNull { task ->
            if (task.isArchived || task.isSkipped || task.isInTrash || !UndatedInboxRules.canAppearInTimeBlocks(task)) {
                return@mapNotNull null
            }
            val start = timedBlockStart(task, deviceZone) ?: return@mapNotNull null
            if (task.kind != LifeItemKind.EVENT && start.toLocalDate() != date) return@mapNotNull null
            val end = start.plusMinutes(task.plannedDurationMinutes().toLong())
            val visibleStart = maxOf(start, dayStart)
            val visibleEnd = if (task.kind == LifeItemKind.EVENT) minOf(end, nextDayStart) else end
            if (visibleEnd <= visibleStart) return@mapNotNull null
            TimeBlock(
                task = task,
                start = visibleStart.toLocalTime(),
                end = visibleEnd.toLocalTime(),
                minutes = Duration.between(visibleStart, visibleEnd).toMinutes().toInt(),
            )
        }.sortedBy { it.start }
    }

    internal fun timedBlockStart(task: Task, deviceZone: ZoneId = ZoneId.systemDefault()): LocalDateTime? =
        task.timedPlanStart(deviceZone)?.takeIf { task.kind in timedKinds }

    /** Görev satırındaki plan aralığı; cihaz saatine çevrilir, gün sınırında bölünmez. */
    fun plannedTimeRange(task: Task, deviceZone: ZoneId = ZoneId.systemDefault()): Pair<LocalTime, LocalTime>? {
        val start = timedBlockStart(task, deviceZone) ?: return null
        return start.toLocalTime() to start.plusMinutes(task.plannedDurationMinutes().toLong()).toLocalTime()
    }

    fun allDayEventsForDay(tasks: List<Task>, date: LocalDate): List<Task> =
        tasks.filter {
            !it.isArchived && !it.isSkipped && !it.isInTrash &&
                it.kind == LifeItemKind.EVENT && it.allDayEventDays != null && it.eventSpans(date)
        }
}

internal const val DEFAULT_TASK_DURATION_MINUTES = 30

internal fun Task.plannedDurationMinutes(): Int =
    if (kind == LifeItemKind.EVENT) estimatedMinutes?.takeIf { it > 0 } ?: 60 else DEFAULT_TASK_DURATION_MINUTES

private fun Task.timedPlanStart(deviceZone: ZoneId = ZoneId.systemDefault()): LocalDateTime? {
    val startDate = date ?: return null
    val time = planTime ?: return null
    if (kind == LifeItemKind.EVENT && allDayEventDays != null) return null
    return startDate.atTime(time).inDeviceScheduleZone(this, deviceZone)
}

private fun LocalDateTime.inDeviceScheduleZone(
    task: Task,
    deviceZone: ZoneId = ZoneId.systemDefault(),
): LocalDateTime = atZone(task.scheduleZone(deviceZone)).withZoneSameInstant(deviceZone).toLocalDateTime()

fun Task.eventFirstDate(): LocalDate? {
    if (kind != LifeItemKind.EVENT) return null
    val start = date ?: return null
    if (allDayEventDays != null) return start
    return timedPlanStart()?.toLocalDate()
        ?: if (scheduleZoneId != null) start.atTime(notificationTime).inDeviceScheduleZone(this).toLocalDate()
        else start
}

/** Inclusive final calendar day, excluding an ending exactly at midnight. */
fun Task.eventLastDate(): LocalDate? {
    if (kind != LifeItemKind.EVENT) return null
    val start = date ?: return null
    allDayEventDays?.takeIf { it > 0 }?.let { return start.plusDays(it.toLong() - 1) }
    return timedPlanStart()?.plusMinutes(plannedDurationMinutes().toLong())
        ?.minusNanos(1)?.toLocalDate() ?: eventFirstDate()
}

fun Task.eventSpans(day: LocalDate): Boolean {
    val start = eventFirstDate() ?: return false
    val last = eventLastDate() ?: return false
    return day in start..last
}

internal fun Task.movedToPlanSlot(date: LocalDate, time: LocalTime): Task = copy(
    date = date,
    planTime = time,
    notificationTime = if (notificationTime == planTime) time else notificationTime,
    rescheduleCount = rescheduleCount + 1,
)
