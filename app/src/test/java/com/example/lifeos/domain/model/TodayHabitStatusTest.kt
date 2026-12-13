package com.example.lifeos.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TodayHabitStatusTest {
    @Test
    fun isDoneForToday_respectsTarget() {
        val habit = Task(
            title = "Su",
            date = LocalDate.now(),
            categoryId = 1L,
            kind = LifeItemKind.HABIT,
            habitTargetPerDay = 2,
        )
        assertFalse(
            TodayHabitStatus(habit = habit, completionCount = 1, targetPerDay = 2).isDoneForToday,
        )
        assertTrue(
            TodayHabitStatus(habit = habit, completionCount = 2, targetPerDay = 2).isDoneForToday,
        )
    }
}
