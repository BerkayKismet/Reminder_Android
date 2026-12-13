package com.example.lifeos.domain

import com.example.lifeos.domain.model.RepeatType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure scheduling rules for repeating tasks.
 * Kept free of Android/Room dependencies so it can be unit-tested.
 */
object RepeatOccurrenceCalculator {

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
            RepeatType.NONE -> false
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
            RepeatType.NONE -> null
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
            RepeatType.NONE -> null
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
