package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyCapacityCalculatorTest {
    private val day = LocalDate.of(2026, 12, 20)
    private val task = Task(title = "Task", date = day, categoryId = 1)

    @Test
    fun fourHoursOfWorkInThreeHoursOverflowsByOneHour() {
        val capacity = DailyCapacityCalculator.forDay(
            tasks = listOf(
                task.copy(estimatedMinutes = 150, planTime = LocalTime.NOON),
                task.copy(estimatedMinutes = 90),
            ),
            date = day,
            availableMinutes = 180,
        )

        assertEquals(180, capacity.availableMinutes)
        assertEquals(240L, capacity.plannedMinutes)
        assertEquals(60L, capacity.overflowMinutes)
    }

    @Test
    fun missingAndNonpositiveEstimatesCountSeparately() {
        val capacity = DailyCapacityCalculator.forDay(
            tasks = listOf(
                task.copy(planTime = LocalTime.NOON),
                task.copy(estimatedMinutes = 0),
                task.copy(estimatedMinutes = -10),
                task.copy(estimatedMinutes = 60),
            ),
            date = day,
            availableMinutes = 60,
        )

        assertEquals(3, capacity.unknownDurationCount)
        assertEquals(60L, capacity.plannedMinutes)
        assertEquals(0L, capacity.overflowMinutes)
    }

    @Test
    fun onlyOpenTasksScheduledForTheSelectedDayCount() {
        val capacity = DailyCapacityCalculator.forDay(
            tasks = listOf(
                task.copy(estimatedMinutes = 30),
                task.copy(date = day.plusDays(1), estimatedMinutes = 90),
                task.copy(date = null, deadlineDate = day),
                task.copy(isCompleted = true, estimatedMinutes = 20),
                task.copy(isArchived = true),
                task.copy(isSkipped = true),
                task.copy(deletedAt = 1),
                task.copy(kind = LifeItemKind.EVENT, estimatedMinutes = 60),
                task.copy(kind = LifeItemKind.REMINDER),
                task.copy(kind = LifeItemKind.HABIT),
                task.copy(kind = LifeItemKind.NOTE),
            ),
            date = day,
            availableMinutes = 0,
        )

        assertEquals(30L, capacity.plannedMinutes)
        assertEquals(30L, capacity.overflowMinutes)
        assertEquals(0, capacity.unknownDurationCount)
    }

    @Test
    fun totalStaysAccurateForLargeEstimatesFromExistingRecords() {
        val capacity = DailyCapacityCalculator.forDay(
            tasks = List(2) { task.copy(estimatedMinutes = Int.MAX_VALUE) },
            date = day,
            availableMinutes = 480,
        )

        assertEquals(Int.MAX_VALUE.toLong() * 2, capacity.plannedMinutes)
    }
}
