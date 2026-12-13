package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeeklyInsightCalculatorTest {

    private val today = LocalDate.of(2026, 12, 10)

    @Test
    fun summarizesWeekAndTopReschedules() {
        val weekTasks = listOf(
            task(1, today, completed = true),
            task(2, today.minusDays(1), rescheduleCount = 3),
            task(3, today.minusDays(2), rescheduleCount = 5),
            task(4, today, kind = LifeItemKind.NOTE),
            task(5, today, kind = LifeItemKind.HABIT),
        )
        val overdue = listOf(
            task(6, today.minusDays(4)),
            task(7, today.minusDays(5), kind = LifeItemKind.NOTE),
        )
        val insight = WeeklyInsightCalculator.summarize(
            weekTasks = weekTasks,
            overdueTasks = overdue,
            habitStreakDays = 4,
            today = today,
            topLimit = 2,
        )
        assertEquals(1, insight.completedCount)
        assertEquals(2, insight.openCount)
        assertEquals(1, insight.overdueCount)
        assertEquals(4, insight.habitStreakDays)
        assertTrue(insight.hasRescheduleInsight)
        assertEquals(listOf(3L, 2L), insight.topRescheduled.map { it.taskId })
        assertEquals(5, insight.topRescheduled.first().rescheduleCount)
    }

    @Test
    fun emptyRescheduleInsightWhenNone() {
        val insight = WeeklyInsightCalculator.summarize(
            weekTasks = listOf(task(1, today)),
            overdueTasks = emptyList(),
            habitStreakDays = 0,
            today = today,
        )
        assertFalse(insight.hasRescheduleInsight)
        assertTrue(insight.topRescheduled.isEmpty())
    }

    private fun task(
        id: Long,
        date: LocalDate,
        completed: Boolean = false,
        rescheduleCount: Int = 0,
        kind: LifeItemKind = LifeItemKind.TASK,
    ) = Task(
        id = id,
        title = "t$id",
        date = date,
        categoryId = 1L,
        kind = kind,
        isCompleted = completed,
        rescheduleCount = rescheduleCount,
    )
}
