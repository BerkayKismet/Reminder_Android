package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PlanAvailabilityFinderTest {
    private val date = LocalDate.of(2026, 12, 20)

    @Test
    fun taskEstimateDoesNotChangeBlockLengthButEventDurationDoes() {
        val task = task(1, 9).copy(estimatedMinutes = 600)
        val event = task(2, 12).copy(kind = LifeItemKind.EVENT, estimatedMinutes = 120)

        assertEquals(
            emptyList<Task>(),
            PlanAvailabilityFinder.conflictsFor(task(3, 10), listOf(task)),
        )
        assertEquals(
            listOf(event),
            PlanAvailabilityFinder.conflictsFor(task(3, 13), listOf(event)),
        )
    }

    @Test
    fun allDayEventConflictsWithTimedTask() {
        val event = task(1, 9).copy(kind = LifeItemKind.EVENT, allDayEventDays = 1)

        assertEquals(listOf(event), PlanAvailabilityFinder.conflictsFor(task(2, 18), listOf(event)))
    }

    private fun task(id: Long, hour: Int) = Task(
        id = id,
        title = "Item $id",
        date = date,
        categoryId = 1,
        planTime = LocalTime.of(hour, 0),
    )
}
