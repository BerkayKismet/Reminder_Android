package com.example.lifeos.domain

import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.GoalProgressEntry
import com.example.lifeos.domain.model.GoalStatus
import com.example.lifeos.domain.model.HabitCompletion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class GoalHistoryTest {
    private val start = LocalDate.of(2026, 3, 1)
    private val goal = Goal(
        id = 1,
        title = "Okuma",
        categoryId = 1,
        startDate = start,
        endDate = start.plusDays(13),
        metricTarget = 20,
        currentValue = 2,
    )

    @Test
    fun correctingAnEntryUpdatesChartTotalAndPace() {
        val later = start.plusDays(2)
        val original = goal.copy(progressHistory = listOf(
            GoalProgressEntry(later, 3),
            GoalProgressEntry(start, 4),
        ))
        val today = start.plusDays(3)
        val before = GoalProgressCalculator.progress(original, today = today)
        assertEquals(9, before.numerator)
        assertEquals(GoalPace.Weekly(7), GoalHistory.pace(original, before, today))

        val corrected = original.copy(progressHistory = listOf(
            GoalProgressEntry(later, 3),
            GoalProgressEntry(start.plusDays(1), 8),
        ))
        assertEquals(
            listOf(GoalHistoryPoint(start.plusDays(1), 8), GoalHistoryPoint(later, 11)),
            GoalHistory.points(corrected, today),
        )
        val after = GoalProgressCalculator.progress(corrected, today = today)
        assertEquals(13, after.numerator)
        assertEquals(GoalPace.Weekly(5), GoalHistory.pace(corrected, after, today))
    }

    @Test
    fun pauseSuppressesWeeklyPaceAndPeriodEndWarning() {
        val active = GoalProgressCalculator.progress(goal, today = start)
        assertEquals(GoalPace.Weekly(9), GoalHistory.pace(goal, active, start))
        assertEquals(GoalPace.Ended(18), GoalHistory.pace(goal, active, start.plusWeeks(2)))
        val paused = goal.copy(status = GoalStatus.PAUSED)
        assertNull(GoalHistory.pace(paused, active, start))
        assertNull(GoalHistory.pace(paused, active, start.plusWeeks(2)))
    }

    @Test
    fun standardPeriodBoundsHistoryAndIncludesFinalDay() {
        val weekly = goal.copy(
            period = GoalPeriod.WEEKLY,
            endDate = null,
            progressHistory = listOf(
                GoalProgressEntry(start.minusDays(1), 7),
                GoalProgressEntry(start.plusDays(6), 3),
                GoalProgressEntry(start.plusWeeks(1), 4),
            ),
        )
        val finalDay = start.plusDays(6)
        assertEquals(finalDay, GoalHistory.deadline(weekly))
        assertEquals(emptyList<GoalHistoryPoint>(), GoalHistory.points(weekly, finalDay.minusDays(1)))
        assertEquals(listOf(GoalHistoryPoint(finalDay, 3)), GoalHistory.points(weekly, finalDay.plusDays(1)))
        val progress = GoalProgressCalculator.progress(weekly, today = finalDay)
        assertEquals(GoalPace.Weekly(15), GoalHistory.pace(weekly, progress, finalDay))
    }

    @Test
    fun linkedHabitProgressIncludesDatedEntriesWithoutCountingManualBaseline() {
        val linked = goal.copy(linkedHabitId = 3, progressHistory = listOf(GoalProgressEntry(start, 5)))
        val progress = GoalProgressCalculator.progress(
            linked,
            habitCompletions = listOf(HabitCompletion(habitId = 3, date = start, count = 2)),
            today = start,
        )
        assertEquals(7, progress.numerator)
    }
}
