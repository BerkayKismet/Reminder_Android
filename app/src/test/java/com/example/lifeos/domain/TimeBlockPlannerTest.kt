package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TimeBlockPlannerTest {
    @Test
    fun blocksForDay_usesEstimatedMinutes() {
        val task = Task(
            title = "Blok",
            date = LocalDate.of(2026, 12, 10),
            categoryId = 1,
            notificationTime = LocalTime.of(10, 0),
            estimatedMinutes = 45,
            kind = LifeItemKind.TASK,
        )
        val blocks = TimeBlockPlanner.blocksForDay(listOf(task))
        assertEquals(1, blocks.size)
        assertEquals(LocalTime.of(10, 0), blocks[0].start)
        assertEquals(LocalTime.of(10, 45), blocks[0].end)
        assertEquals(45, blocks[0].minutes)
    }

    @Test
    fun blocksForDay_defaultsEventToSixtyMinutes() {
        val event = Task(
            title = "Toplantı",
            date = LocalDate.of(2026, 12, 10),
            categoryId = 1,
            notificationTime = LocalTime.of(14, 0),
            kind = LifeItemKind.EVENT,
        )
        val blocks = TimeBlockPlanner.blocksForDay(listOf(event))
        assertEquals(LocalTime.of(15, 0), blocks[0].end)
    }
}
