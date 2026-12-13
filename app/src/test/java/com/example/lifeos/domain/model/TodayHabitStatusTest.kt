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

    @Test
    fun weeklyTarget_reportsProgressWithoutJudgment() {
        val habit = Task(
            title = "Yürü",
            date = LocalDate.now(),
            categoryId = 1L,
            kind = LifeItemKind.HABIT,
            habitTargetPerWeek = 5,
        )
        val status = TodayHabitStatus(
            habit = habit,
            completionCount = 0,
            targetPerDay = 1,
            weekDaysDone = 3,
            targetPerWeek = 5,
        )
        assertTrue(status.hasWeeklyTarget)
        assertFalse(status.isWeekGoalMet)
        assertFalse(status.isDoneForToday)

        assertTrue(
            status.copy(weekDaysDone = 5).isWeekGoalMet,
        )
    }
}
