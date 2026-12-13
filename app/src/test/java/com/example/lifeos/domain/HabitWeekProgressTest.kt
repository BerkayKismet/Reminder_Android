package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitWeekProgressTest {

    @Test
    fun daysMetThisWeek_countsOnlyCurrentWeekThroughToday() {
        val monday = LocalDate.of(2026, 3, 9) // Monday
        val wednesday = monday.plusDays(2)
        val done = setOf(
            monday,
            monday.plusDays(1),
            wednesday,
            monday.minusDays(1), // previous Sunday — ignored
        )

        assertEquals(3, HabitWeekProgress.daysMetThisWeek(done, today = wednesday))
    }

    @Test
    fun isWeekGoalMet_requiresTarget() {
        assertFalse(HabitWeekProgress.isWeekGoalMet(daysMet = 5, targetPerWeek = 0))
        assertTrue(HabitWeekProgress.isWeekGoalMet(daysMet = 3, targetPerWeek = 3))
        assertFalse(HabitWeekProgress.isWeekGoalMet(daysMet = 2, targetPerWeek = 5))
    }

    @Test
    fun normalizeTargetPerWeek_clampsToZeroThroughSeven() {
        assertEquals(0, HabitWeekProgress.normalizeTargetPerWeek(-1))
        assertEquals(7, HabitWeekProgress.normalizeTargetPerWeek(99))
        assertEquals(5, HabitWeekProgress.normalizeTargetPerWeek(5))
    }
}
