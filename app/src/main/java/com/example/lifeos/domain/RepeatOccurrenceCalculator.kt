package com.example.lifeos.domain

import com.example.lifeos.domain.model.MonthlyRepeatPattern
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Pure scheduling rules for repeating tasks.
 * Kept free of Android/Room dependencies so it can be unit-tested.
 */
object RepeatOccurrenceCalculator {

    fun firstOnOrAfter(
        start: LocalDate,
        type: RepeatType,
        options: RepeatOptions,
    ): LocalDate = when {
        type == RepeatType.WEEKLY && options.weekDaysMask != 0 ->
            FlexibleRepeatRules.nextOnOrAfter(start, FlexibleRepeatRules.fromMask(options.weekDaysMask))
                ?: start
        type == RepeatType.MONTHLY && options.monthlyPattern != MonthlyRepeatPattern.DAY_OF_MONTH ->
            monthlyDate(start, options.monthlyPattern).takeUnless { it.isBefore(start) }
                ?: monthlyDate(start.plusMonths(1), options.monthlyPattern)
        else -> start
    }

    fun seriesDates(
        anchor: LocalDate,
        type: RepeatType,
        repeatInterval: Int,
        options: RepeatOptions,
    ): Sequence<LocalDate> {
        if (type == RepeatType.NONE) return emptySequence()
        if (type == RepeatType.AFTER_COMPLETION) {
            return sequenceOf(anchor).filter { options.endDate == null || it <= options.endDate }
        }
        val interval = repeatInterval.coerceAtLeast(1)
        val days = FlexibleRepeatRules.fromMask(options.weekDaysMask)
        val futureDates = when {
            type == RepeatType.WEEKLY && days.isNotEmpty() -> {
                val anchorWeek = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                generateSequence(anchorWeek) { it.plusWeeks(interval.toLong()) }
                    .flatMap { week -> days.asSequence().map { week.plusDays(it.ordinal.toLong()) } }
                    .dropWhile { !it.isAfter(anchor) }
            }
            type == RepeatType.MONTHLY && options.monthlyPattern != MonthlyRepeatPattern.DAY_OF_MONTH ->
                generateSequence(anchor.withDayOfMonth(1)) { it.plusMonths(interval.toLong()) }
                    .map { monthlyDate(it, options.monthlyPattern) }
                    .dropWhile { !it.isAfter(anchor) }
            else -> generateSequence(1L) { it + 1 }
                .mapNotNull { occurrenceAt(anchor, type, interval, it) }
        }
        return (sequenceOf(anchor) + futureDates)
            .take(options.totalOccurrences ?: Int.MAX_VALUE)
            .takeWhile { options.endDate == null || !it.isAfter(options.endDate) }
    }

    fun occursOn(task: Task, targetDate: LocalDate): Boolean {
        if (task.repeatType == RepeatType.AFTER_COMPLETION) return false
        val origin = task.repeatOptions.scheduleOrigin
        if (origin != null) {
            return datesFromTemplate(task).firstOrNull { it >= targetDate } == targetDate
        }
        val anchor = task.date ?: return false
        if (!targetDate.isAfter(anchor)) return false
        val options = task.repeatOptions
        if (options == RepeatOptions()) {
            return occursOn(anchor, task.repeatType, task.repeatInterval, targetDate)
        }
        return seriesDates(anchor, task.repeatType, task.repeatInterval, options)
            .firstOrNull { !it.isBefore(targetDate) } == targetDate
    }

    fun upcomingThrough(task: Task, endInclusive: LocalDate): List<LocalDate> {
        if (task.repeatType == RepeatType.AFTER_COMPLETION) return emptyList()
        if (task.repeatOptions.scheduleOrigin != null) {
            return datesFromTemplate(task).takeWhile { it <= endInclusive }.take(366).toList()
        }
        val anchor = task.date ?: return emptyList()
        if (task.repeatOptions == RepeatOptions()) {
            return occurrencesBetween(anchor, task.repeatType, task.repeatInterval, anchor, endInclusive)
        }
        return seriesDates(anchor, task.repeatType, task.repeatInterval, task.repeatOptions)
            .drop(1)
            .takeWhile { !it.isAfter(endInclusive) }
            .take(366)
            .toList()
    }

    internal fun datesFromTemplate(task: Task): Sequence<LocalDate> {
        val origin = task.repeatOptions.scheduleOrigin ?: return emptySequence()
        val from = task.repeatOptions.scheduleFrom ?: origin
        val until = task.repeatOptions.scheduleUntil
        return seriesDates(origin, task.repeatType, task.repeatInterval, task.repeatOptions)
            .dropWhile { it < from }
            .takeWhile { until == null || it <= until }
    }

    private fun monthlyDate(month: LocalDate, pattern: MonthlyRepeatPattern): LocalDate = when (pattern) {
        MonthlyRepeatPattern.DAY_OF_MONTH -> month
        MonthlyRepeatPattern.SECOND_MONDAY ->
            month.with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY))
        MonthlyRepeatPattern.LAST_WORKDAY -> {
            val last = month.with(TemporalAdjusters.lastDayOfMonth())
            when (last.dayOfWeek) {
                DayOfWeek.SATURDAY -> last.minusDays(1)
                DayOfWeek.SUNDAY -> last.minusDays(2)
                else -> last
            }
        }
    }

    fun occursOn(
        anchorDate: LocalDate,
        repeatType: RepeatType,
        repeatInterval: Int,
        targetDate: LocalDate,
    ): Boolean {
        if (!targetDate.isAfter(anchorDate)) return false

        return when (repeatType) {
            RepeatType.DAILY, RepeatType.CUSTOM -> {
                val days = ChronoUnit.DAYS.between(anchorDate, targetDate)
                (repeatInterval > 0) && ((days % repeatInterval) == 0L)
            }
            RepeatType.WEEKLY -> {
                val interval = repeatInterval.coerceAtLeast(1)
                val weeks = ChronoUnit.WEEKS.between(anchorDate, targetDate)
                (anchorDate.dayOfWeek == targetDate.dayOfWeek) &&
                    (weeks > 0) &&
                    ((weeks % interval) == 0L)
            }
            // Always derive from the anchor (not the previous occurrence) so month-end
            // anchors keep their preferred day: Jan 31 -> Feb 28 -> Mar 31.
            RepeatType.MONTHLY, RepeatType.YEARLY ->
                matchesAnchorOffset(anchorDate, repeatType, repeatInterval, targetDate)
            RepeatType.NONE, RepeatType.AFTER_COMPLETION -> false
        }
    }

    fun nextAfter(
        fromDate: LocalDate,
        repeatType: RepeatType,
        repeatInterval: Int,
        preferredDayOfMonth: Int = fromDate.dayOfMonth,
    ): LocalDate? {
        val interval = repeatInterval.coerceAtLeast(1)
        return when (repeatType) {
            RepeatType.DAILY, RepeatType.CUSTOM -> fromDate.plusDays(interval.toLong())
            RepeatType.WEEKLY -> fromDate.plusWeeks(interval.toLong())
            RepeatType.MONTHLY -> fromDate.plusMonths(interval.toLong()).withPreferredDay(preferredDayOfMonth)
            RepeatType.YEARLY -> fromDate.plusYears(interval.toLong()).withPreferredDay(preferredDayOfMonth)
            RepeatType.NONE, RepeatType.AFTER_COMPLETION -> null
        }
    }

    fun occurrencesBetween(
        anchorDate: LocalDate,
        repeatType: RepeatType,
        repeatInterval: Int,
        startExclusive: LocalDate,
        endInclusive: LocalDate,
        maxCount: Int = 366,
    ): List<LocalDate> {
        if (repeatType == RepeatType.NONE) return emptyList()

        val interval = repeatInterval.coerceAtLeast(1)
        val result = ArrayList<LocalDate>()
        var step = 1L

        while (result.size < maxCount && step < 10_000) {
            val candidate = occurrenceAt(anchorDate, repeatType, interval, step) ?: break
            if (candidate.isAfter(endInclusive)) break
            if (candidate.isAfter(startExclusive)) {
                result.add(candidate)
            }
            step++
        }
        return result
    }

    private fun matchesAnchorOffset(
        anchorDate: LocalDate,
        repeatType: RepeatType,
        repeatInterval: Int,
        targetDate: LocalDate,
        maxSteps: Int = 2400,
    ): Boolean {
        val interval = repeatInterval.coerceAtLeast(1)
        var step = 1L
        while (step <= maxSteps) {
            val candidate = occurrenceAt(anchorDate, repeatType, interval, step) ?: return false
            if (candidate == targetDate) return true
            if (candidate.isAfter(targetDate)) return false
            step++
        }
        return false
    }

    private fun occurrenceAt(
        anchorDate: LocalDate,
        repeatType: RepeatType,
        interval: Int,
        step: Long,
    ): LocalDate? {
        val offset = step * interval
        return when (repeatType) {
            RepeatType.DAILY, RepeatType.CUSTOM -> anchorDate.plusDays(offset)
            RepeatType.WEEKLY -> anchorDate.plusWeeks(offset)
            RepeatType.MONTHLY ->
                anchorDate.plusMonths(offset).withPreferredDay(anchorDate.dayOfMonth)
            RepeatType.YEARLY ->
                anchorDate.plusYears(offset).withPreferredDay(anchorDate.dayOfMonth)
            RepeatType.NONE, RepeatType.AFTER_COMPLETION -> null
        }
    }

    /**
     * LocalDate.plusMonths/plusYears already clamps overflowing days (Jan 31 + 1 month
     * -> Feb 28). Re-applying the preferred day restores later months (Mar 31) after a
     * short month, instead of permanently drifting to day 28.
     */
    private fun LocalDate.withPreferredDay(preferredDayOfMonth: Int): LocalDate {
        val day = preferredDayOfMonth.coerceIn(1, lengthOfMonth())
        return if (dayOfMonth == day) this else withDayOfMonth(day)
    }
}
