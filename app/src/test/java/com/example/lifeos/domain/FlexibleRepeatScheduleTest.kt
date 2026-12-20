package com.example.lifeos.domain

import com.example.lifeos.domain.model.MonthlyRepeatPattern
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FlexibleRepeatScheduleTest {
    @Test
    fun lastWorkdayPreviewSkipsWeekendsAndStopsAtInclusiveEnd() {
        val options = RepeatOptions(
            monthlyPattern = MonthlyRepeatPattern.LAST_WORKDAY,
            endDate = LocalDate.parse("2026-05-29"),
            totalOccurrences = 5,
        )
        val dates = preview("2026-02-01", options)
        assertEquals(listOf("2026-02-27", "2026-03-31", "2026-04-30", "2026-05-29"), dates)
    }

    @Test
    fun secondMondayPreviewStartsInNextMonthAfterThatMonthsDate() {
        val dates = preview(
            "2026-01-13",
            RepeatOptions(monthlyPattern = MonthlyRepeatPattern.SECOND_MONDAY),
        )
        assertEquals(
            listOf("2026-02-09", "2026-03-09", "2026-04-13", "2026-05-11", "2026-06-08"),
            dates,
        )
    }

    @Test
    fun weeklyPreviewUsesAllSelectedDaysInEachActiveWeek() {
        val start = LocalDate.parse("2026-03-10")
        val options = RepeatOptions(weekDaysMask = 2 or 8, totalOccurrences = 5)
        val dates = RepeatOccurrenceCalculator.seriesDates(start, RepeatType.WEEKLY, 2, options)
            .map(LocalDate::toString).toList()

        assertEquals(listOf("2026-03-10", "2026-03-12", "2026-03-24", "2026-03-26", "2026-04-07"), dates)
    }

    private fun preview(start: String, options: RepeatOptions): List<String> {
        val type = RepeatType.MONTHLY
        val first = RepeatOccurrenceCalculator.firstOnOrAfter(LocalDate.parse(start), type, options)
        return RepeatOccurrenceCalculator.seriesDates(first, type, 1, options)
            .take(5).map(LocalDate::toString).toList()
    }
}
