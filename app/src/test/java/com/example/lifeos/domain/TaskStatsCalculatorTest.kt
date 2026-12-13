package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TaskStatsCalculatorTest {

    @Test
    fun streakIncludesTodayWhenCompleted() {
        val today = LocalDate.of(2026, 3, 10)
        val dates = setOf(
            today,
            today.minusDays(1),
            today.minusDays(2),
        )
        assertEquals(3, TaskStatsCalculator.streakDays(dates, today))
    }

    @Test
    fun streakFallsBackToYesterdayWhenTodayEmpty() {
        val today = LocalDate.of(2026, 3, 10)
        val dates = setOf(
            today.minusDays(1),
            today.minusDays(2),
        )
        assertEquals(2, TaskStatsCalculator.streakDays(dates, today))
    }

    @Test
    fun strictModeBreaksOnGap() {
        val today = LocalDate.of(2026, 3, 10)
        val dates = setOf(
            today,
            today.minusDays(2),
        )
        assertEquals(
            1,
            TaskStatsCalculator.streakDays(dates, today, maxForgivenMisses = 0),
        )
    }

    @Test
    fun forgivesSingleMissInsideStreak() {
        val today = LocalDate.of(2026, 3, 10)
        val dates = setOf(
            today,
            today.minusDays(2),
            today.minusDays(3),
        )
        val result = TaskStatsCalculator.calculateStreak(dates, today)
        assertEquals(3, result.days)
        assertEquals(1, result.forgivenMisses)
    }

    @Test
    fun doesNotForgiveTwoConsecutiveMissesWithDefaultBudget() {
        val today = LocalDate.of(2026, 3, 10)
        val dates = setOf(
            today,
            today.minusDays(3),
        )
        val result = TaskStatsCalculator.calculateStreak(dates, today)
        assertEquals(1, result.days)
        assertEquals(0, result.forgivenMisses)
    }

    @Test
    fun emptyDatesHaveZeroStreak() {
        assertEquals(0, TaskStatsCalculator.streakDays(emptySet(), LocalDate.of(2026, 3, 10)))
    }
}
