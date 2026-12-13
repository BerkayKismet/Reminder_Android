package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TodayLoadCalculatorTest {

    private val today = LocalDate.of(2026, 12, 10)

    @Test
    fun sumsEstimatesForOpenTimedTasks() {
        val tasks = listOf(
            task(id = 1, minutes = 30),
            task(id = 2, minutes = 15, kind = LifeItemKind.EVENT),
            task(id = 3, minutes = 20, completed = true),
            task(id = 4, minutes = null),
            task(id = 5, minutes = 10, kind = LifeItemKind.NOTE),
        )
        val summary = TodayLoadCalculator.summarize(tasks)
        assertEquals(45, summary.estimatedMinutes)
        assertEquals(2, summary.tasksWithEstimate)
        assertEquals(3, summary.openTimedTasks)
        assertTrue(summary.hasAnyEstimate)
    }

    @Test
    fun emptyWhenNoEstimates() {
        val summary = TodayLoadCalculator.summarize(
            listOf(task(id = 1, minutes = null)),
        )
        assertEquals(0, summary.estimatedMinutes)
        assertEquals(0, summary.tasksWithEstimate)
        assertFalse(summary.hasAnyEstimate)
    }

    private fun task(
        id: Long,
        minutes: Int?,
        kind: LifeItemKind = LifeItemKind.TASK,
        completed: Boolean = false,
    ) = Task(
        id = id,
        title = "t$id",
        date = today,
        categoryId = 1L,
        kind = kind,
        estimatedMinutes = minutes,
        isCompleted = completed,
    )
}
