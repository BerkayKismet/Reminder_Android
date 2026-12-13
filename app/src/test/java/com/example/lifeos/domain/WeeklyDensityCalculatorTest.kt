package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeeklyDensityCalculatorTest {
    @Test
    fun forWeek_sumsEstimatesByDay() {
        val monday = LocalDate.of(2026, 12, 7)
        val tasks = listOf(
            Task(
                title = "A",
                date = monday,
                categoryId = 1,
                estimatedMinutes = 60,
                kind = LifeItemKind.TASK,
            ),
            Task(
                title = "B",
                date = monday,
                categoryId = 1,
                estimatedMinutes = 30,
                kind = LifeItemKind.EVENT,
            ),
            Task(
                title = "C",
                date = monday.plusDays(2),
                categoryId = 1,
                estimatedMinutes = 90,
                kind = LifeItemKind.TASK,
            ),
        )

        val density = WeeklyDensityCalculator.forWeek(tasks, monday)
        assertEquals(monday, density.weekStart)
        assertEquals(7, density.days.size)
        assertEquals(2, density.days[0].taskCount)
        assertEquals(90, density.days[0].estimatedMinutes)
        assertEquals(1, density.days[2].taskCount)
        assertTrue(density.days[0].intensity > 0f)
    }
}
