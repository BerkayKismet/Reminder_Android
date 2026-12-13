package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TodayWidgetSummaryCalculatorTest {

    @Test
    fun countsOpenTimedAndHabits() {
        val items = listOf(
            TodayWidgetItem(1, "A", TodayWidgetItemKind.TASK, checked = false, showSnooze = false),
            TodayWidgetItem(2, "B", TodayWidgetItemKind.EVENT, checked = true, showSnooze = false),
            TodayWidgetItem(3, "C", TodayWidgetItemKind.HABIT, checked = false, showSnooze = false),
            TodayWidgetItem(4, "D", TodayWidgetItemKind.HABIT, checked = true, showSnooze = false),
        )
        val summary = TodayWidgetSummaryCalculator.from(items)
        assertEquals(1, summary.openTimedCount)
        assertEquals(1, summary.habitsRemaining)
    }
}
