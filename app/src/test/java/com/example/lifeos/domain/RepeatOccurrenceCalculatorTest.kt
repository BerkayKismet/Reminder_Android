package com.example.lifeos.domain

import com.example.lifeos.domain.model.RepeatType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RepeatOccurrenceCalculatorTest {

    @Test
    fun dailyOccursOnInterval() {
        val anchor = LocalDate.of(2026, 1, 1)
        assertTrue(
            RepeatOccurrenceCalculator.occursOn(anchor, RepeatType.DAILY, 2, LocalDate.of(2026, 1, 3))
        )
        assertFalse(
            RepeatOccurrenceCalculator.occursOn(anchor, RepeatType.DAILY, 2, LocalDate.of(2026, 1, 2))
        )
        assertFalse(
            RepeatOccurrenceCalculator.occursOn(anchor, RepeatType.DAILY, 2, anchor)
        )
    }

    @Test
    fun weeklyRequiresSameWeekday() {
        val anchor = LocalDate.of(2026, 1, 5) // Monday
        assertTrue(
            RepeatOccurrenceCalculator.occursOn(
                anchor,
                RepeatType.WEEKLY,
                1,
                LocalDate.of(2026, 1, 12)
            )
        )
        assertFalse(
            RepeatOccurrenceCalculator.occursOn(
                anchor,
                RepeatType.WEEKLY,
                1,
                LocalDate.of(2026, 1, 13)
            )
        )
    }

    @Test
    fun weeklyRespectsInterval() {
        val anchor = LocalDate.of(2026, 1, 5) // Monday
        assertTrue(
            RepeatOccurrenceCalculator.occursOn(
                anchor,
                RepeatType.WEEKLY,
                2,
                LocalDate.of(2026, 1, 19)
            )
        )
        assertFalse(
            RepeatOccurrenceCalculator.occursOn(
                anchor,
                RepeatType.WEEKLY,
                2,
                LocalDate.of(2026, 1, 12)
            )
        )
        assertEquals(
            LocalDate.of(2026, 1, 19),
            RepeatOccurrenceCalculator.nextAfter(anchor, RepeatType.WEEKLY, 2)
        )
    }

    @Test
    fun monthlyMonthEndKeepsPreferredDayAcrossShortMonths() {
        val anchor = LocalDate.of(2026, 1, 31)
        val february = LocalDate.of(2026, 2, 28)
        val march = LocalDate.of(2026, 3, 31)
        val april = LocalDate.of(2026, 4, 30)

        assertEquals(february, RepeatOccurrenceCalculator.nextAfter(anchor, RepeatType.MONTHLY, 1))
        assertEquals(
            march,
            RepeatOccurrenceCalculator.nextAfter(
                fromDate = february,
                repeatType = RepeatType.MONTHLY,
                repeatInterval = 1,
                preferredDayOfMonth = anchor.dayOfMonth,
            )
        )
        assertTrue(RepeatOccurrenceCalculator.occursOn(anchor, RepeatType.MONTHLY, 1, february))
        assertTrue(RepeatOccurrenceCalculator.occursOn(anchor, RepeatType.MONTHLY, 1, march))
        assertTrue(RepeatOccurrenceCalculator.occursOn(anchor, RepeatType.MONTHLY, 1, april))
        assertEquals(
            listOf(february, march, april),
            RepeatOccurrenceCalculator.occurrencesBetween(
                anchorDate = anchor,
                repeatType = RepeatType.MONTHLY,
                repeatInterval = 1,
                startExclusive = anchor,
                endInclusive = april,
            )
        )
        assertFalse(
            RepeatOccurrenceCalculator.occursOn(
                anchor,
                RepeatType.MONTHLY,
                1,
                LocalDate.of(2026, 2, 27)
            )
        )
    }

    @Test
    fun occurrencesBetweenRespectsEndDate() {
        val anchor = LocalDate.of(2026, 1, 1)
        val dates = RepeatOccurrenceCalculator.occurrencesBetween(
            anchorDate = anchor,
            repeatType = RepeatType.DAILY,
            repeatInterval = 1,
            startExclusive = anchor,
            endInclusive = LocalDate.of(2026, 1, 4)
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 2),
                LocalDate.of(2026, 1, 3),
                LocalDate.of(2026, 1, 4)
            ),
            dates
        )
    }
}
