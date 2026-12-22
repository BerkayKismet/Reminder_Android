package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class WorkAvailabilityTest {
    private val sunday = LocalDate.of(2026, 12, 20)
    private val monday = sunday.plusDays(1)
    private val workHours = WorkAvailability(
        mapOf(
            WorkDay.Weekly(DayOfWeek.MONDAY) to listOf(WorkWindow(540, 720), WorkWindow(780, 1020)),
            WorkDay.Weekly(DayOfWeek.SUNDAY) to emptyList(),
            WorkDay.Exception(sunday.plusWeeks(1)) to listOf(WorkWindow(600, 660)),
        ),
    )

    @Test
    fun searchRespectsTwoWindowsAndSubtractsAnOccupiedBlock() {
        val meeting = Task(id = 1, categoryId = 1, title = "Meeting", date = monday, planTime = LocalTime.of(10, 0), estimatedMinutes = 60)
        val result = PlanAvailabilityFinder.forDay(listOf(meeting), monday, 45, 0, 0, workHours)

        assertEquals(
            listOf(WorkWindow(540, 600), WorkWindow(660, 720), WorkWindow(780, 1020)).map { it.on(monday) },
            result.availableIntervals,
        )
        assertEquals(420, workHours.capacityOn(monday, 480))
    }

    @Test
    fun onlyTheDatedSundayExceptionIsOpen() {
        val exception = sunday.plusWeeks(1)
        assertTrue(PlanAvailabilityFinder.forDay(emptyList(), sunday, 30, 0, 0, workHours).availableIntervals.isEmpty())
        assertEquals(
            listOf(WorkWindow(600, 660).on(exception)),
            PlanAvailabilityFinder.forDay(emptyList(), exception, 60, 0, 0, workHours).availableIntervals,
        )
        assertTrue(PlanAvailabilityFinder.forDay(emptyList(), exception, 61, 0, 0, workHours).availableIntervals.isEmpty())
        assertEquals(0, workHours.capacityOn(sunday, 480))
        assertEquals(60, workHours.capacityOn(exception, 480))
    }

    @Test
    fun weeklyDistributionUsesExceptionAndRejectsRemovedExceptionAtConfirmation() {
        val exception = sunday.plusWeeks(1)
        val task = Task(id = 1, categoryId = 1, title = "Task", date = sunday, estimatedMinutes = 60)
        val now = exception.atTime(8, 0)
        val preview = WeeklyDistributionPlanner.preview(listOf(task), setOf(task.id), now, 480, workHours)
        assertEquals(WorkWindow(600, 660).on(exception), preview.placements.single().interval)
        assertEquals(LocalTime.of(10, 0), WeeklyDistributionPlanner.confirmedUpdates(listOf(task), preview, now, workHours)?.single()?.planTime)

        val withoutException = WorkAvailability(workHours.rules - WorkDay.Exception(exception))
        assertNull(WeeklyDistributionPlanner.confirmedUpdates(listOf(task), preview, now, withoutException))
    }

    @Test
    fun timeSuggestionSkipsClosedSundayAndRevalidatesItsSlot() {
        val task = Task(id = 1, categoryId = 1, title = "Task", date = sunday, planTime = LocalTime.of(10, 0))
        val now = sunday.atTime(8, 0)
        val slot = monday.atTime(9, 0)
        assertEquals(slot, TaskPlanningRules.alternateSlot(task, now, listOf(task), workHours))
        assertTrue(TaskPlanningRules.canApplyAlternateSlot(task, slot, now, listOf(task), workHours))
        val closedMonday = WorkAvailability(workHours.rules + (WorkDay.Exception(monday) to emptyList()))
        assertFalse(TaskPlanningRules.canApplyAlternateSlot(task, slot, now, listOf(task), closedMonday))

        assertEquals(TaskPlanningRules.alternateSlot(task, now), TaskPlanningRules.alternateSlot(task, now, listOf(task), WorkAvailability()))
    }

    @Test
    fun adjacentWindowsFormOneUsableIntervalAndMissingRulesPreserveDefaults() {
        val adjacent = WorkAvailability(
            mapOf(WorkDay.Exception(monday) to listOf(WorkWindow(540, 570), WorkWindow(570, 600))),
        )
        assertEquals(
            listOf(WorkWindow(540, 600).on(monday)),
            PlanAvailabilityFinder.forDay(emptyList(), monday, 60, 0, 0, adjacent).availableIntervals,
        )
        assertEquals(
            listOf(WorkWindow(0, 1440).on(sunday)),
            PlanAvailabilityFinder.forDay(emptyList(), sunday, 60, 0, 0, adjacent).availableIntervals,
        )
    }
}
