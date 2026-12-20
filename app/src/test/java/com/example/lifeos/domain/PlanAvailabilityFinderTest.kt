package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PlanAvailabilityFinderTest {
    private val date = LocalDate.of(2026, 12, 20)

    @Test
    fun preparationAndTravelCauseConflictAndReduceAvailableIntervals() {
        val first = task("First", date, 9, 0)
        val second = task("Second", date, 10, 15)
        val tasks = listOf(first, second)

        assertTrue(PlanAvailabilityFinder.forDay(tasks, date, 30, 0, 0).conflicts.isEmpty())

        val result = PlanAvailabilityFinder.forDay(tasks, date, 30, 10, 10)

        assertEquals(
            listOf(PlanConflict(first, second, PlanInterval(date.atTime(10, 5), date.atTime(10, 10)))),
            result.conflicts,
        )
        assertEquals(
            listOf(
                PlanInterval(date.atTime(0, 10), date.atTime(8, 40)),
                PlanInterval(date.atTime(11, 35), date.atTime(23, 50)),
            ),
            result.availableIntervals,
        )
    }

    @Test
    fun fullyOccupiedDayCanBeChangedWithoutChangingExistingRecords() {
        val event = task("All day", date, 9, 0).copy(kind = LifeItemKind.EVENT, allDayEventDays = 2)
        val timed = task("Meeting", date.plusDays(1), 12, 0)
        val tasks = listOf(event, timed)

        val blocked = PlanAvailabilityFinder.forDay(tasks, date.plusDays(1), 30, 0, 0)
        assertTrue(blocked.availableIntervals.isEmpty())
        assertEquals(listOf(event to timed), blocked.conflicts.map { it.first to it.second })

        val otherDay = date.plusDays(2)
        val open = PlanAvailabilityFinder.forDay(tasks, otherDay, 1440, 0, 0)
        assertEquals(
            listOf(PlanInterval(otherDay.atStartOfDay(), otherDay.plusDays(1).atStartOfDay())),
            open.availableIntervals,
        )
        assertEquals(date, tasks.first().date)
        assertEquals(date.plusDays(1), tasks.last().date)
    }

    @Test
    fun overnightEndAndNextDayPreparationAreClippedToSearchDay() {
        val previous = task("Overnight", date.minusDays(1), 23, 30)
        val next = task("Early", date.plusDays(1), 0, 5)
        val result = PlanAvailabilityFinder.forDay(listOf(previous, next), date, 30, 10, 5)

        assertEquals(
            listOf(PlanInterval(date.atTime(0, 45), date.atTime(23, 50))),
            result.availableIntervals,
        )
    }

    @Test
    fun touchingBlocksDoNotConflictAndExactFitCounts() {
        val first = task("First", date, 0, 0)
        val second = task("Second", date, 1, 0)
        val last = task("Last", date, 2, 30).copy(estimatedMinutes = 1290)
        val result = PlanAvailabilityFinder.forDay(listOf(first, second, last), date, 30, 0, 0)

        assertTrue(result.conflicts.isEmpty())
        assertEquals(listOf(PlanInterval(date.atTime(2, 0), date.atTime(2, 30))), result.availableIntervals)
        assertTrue(
            PlanAvailabilityFinder.forDay(listOf(first, second, last), date, 31, 0, 0)
                .availableIntervals.isEmpty(),
        )
    }

    @Test
    fun inactiveUntimedAndNonPlanningRecordsDoNotOccupyTime() {
        val base = task("Base", date, 9, 0)
        val tasks = listOf(
            base.copy(isCompleted = true),
            base.copy(isArchived = true),
            base.copy(isSkipped = true),
            base.copy(date = null),
            base.copy(planTime = null),
            base.copy(kind = LifeItemKind.NOTE),
        )
        val result = PlanAvailabilityFinder.forDay(tasks, date, 1440, 0, 0)

        assertTrue(result.conflicts.isEmpty())
        assertEquals(listOf(PlanInterval(date.atStartOfDay(), date.plusDays(1).atStartOfDay())), result.availableIntervals)
    }

    private fun task(title: String, day: LocalDate, hour: Int, minute: Int) = Task(
        title = title,
        date = day,
        categoryId = 1,
        planTime = LocalTime.of(hour, minute),
        estimatedMinutes = 60,
    )
}
