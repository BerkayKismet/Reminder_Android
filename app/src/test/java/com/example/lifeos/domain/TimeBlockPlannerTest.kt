package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TimeBlockPlannerTest {
    @Test
    fun weekDatesSpansMondayThroughSundayAcrossYearBoundary() {
        val monday = LocalDate.of(2025, 12, 29)
        assertEquals(
            List(7) { monday.plusDays(it.toLong()) },
            TimeBlockPlanner.weekDates(LocalDate.of(2026, 1, 1)),
        )
    }

    private val date = LocalDate.of(2026, 12, 10)

    @Test
    fun overnightEventIsClippedAtMidnight() {
        val event = Task(
            title = "Night event",
            date = date,
            categoryId = 1,
            kind = LifeItemKind.EVENT,
            planTime = LocalTime.of(23, 30),
            estimatedMinutes = 90,
        )
        val first = TimeBlockPlanner.blocksForDay(listOf(event), date).single()
        assertEquals(LocalTime.of(23, 30), first.start)
        assertTrue(first.endsAtDayBoundary)
        assertEquals(30, first.minutes)
        val second = TimeBlockPlanner.blocksForDay(listOf(event), date.plusDays(1)).single()
        assertEquals(LocalTime.MIDNIGHT, second.start)
        assertEquals(LocalTime.of(1, 0), second.end)
        assertEquals(60, second.minutes)
        assertTrue(TimeBlockPlanner.blocksForDay(listOf(event), date.plusDays(2)).isEmpty())
        val endsAtMidnight = event.copy(estimatedMinutes = 30)
        assertTrue(TimeBlockPlanner.blocksForDay(listOf(endsAtMidnight), date.plusDays(1)).isEmpty())
        assertEquals(date, endsAtMidnight.eventLastDate())
    }

    @Test
    fun fixedZoneMeetingCanMoveToThePreviousLocalDay() {
        val event = Task(
            title = "Tokyo meeting",
            date = date,
            categoryId = 1,
            kind = LifeItemKind.EVENT,
            planTime = LocalTime.of(2, 0),
            scheduleZoneId = "Asia/Tokyo",
        )
        val istanbul = ZoneId.of("Europe/Istanbul")
        val previousDay = TimeBlockPlanner.blocksForDay(listOf(event), date.minusDays(1), istanbul)
        assertEquals(LocalTime.of(20, 0), previousDay.single().start)
        assertTrue(TimeBlockPlanner.blocksForDay(listOf(event), date, istanbul).isEmpty())
    }

    @Test
    fun allDayEventAppearsOnItsDaysWithoutAnHourlyBlock() {
        val event = Task(
            title = "All-day event",
            date = date,
            categoryId = 1,
            kind = LifeItemKind.EVENT,
            planTime = LocalTime.NOON,
            allDayEventDays = 2,
        )
        assertEquals(listOf(event), TimeBlockPlanner.allDayEventsForDay(listOf(event), date))
        assertEquals(listOf(event), TimeBlockPlanner.allDayEventsForDay(listOf(event), date.plusDays(1)))
        assertTrue(TimeBlockPlanner.allDayEventsForDay(listOf(event), date.plusDays(2)).isEmpty())
        assertTrue(TimeBlockPlanner.blocksForDay(listOf(event), date).isEmpty())
        assertTrue(TimeBlockPlanner.blocksForDay(listOf(event), date.plusDays(1)).isEmpty())
    }

    @Test
    fun plannedTimeRange_usesDeviceZoneAndSkipsUntimedItems() {
        val istanbul = ZoneId.of("Europe/Istanbul")
        val task = Task(
            title = "Blok",
            date = date,
            categoryId = 1,
            planTime = LocalTime.of(10, 0),
            estimatedMinutes = 45,
        )
        assertEquals(
            LocalTime.of(10, 0) to LocalTime.of(10, 45),
            TimeBlockPlanner.plannedTimeRange(task, istanbul),
        )
        assertEquals(
            LocalTime.of(4, 0) to LocalTime.of(4, 45),
            TimeBlockPlanner.plannedTimeRange(task.copy(scheduleZoneId = "Asia/Tokyo"), istanbul),
        )
        assertEquals(null, TimeBlockPlanner.plannedTimeRange(task.copy(planTime = null), istanbul))
        val allDay = task.copy(kind = LifeItemKind.EVENT, allDayEventDays = 1)
        assertEquals(null, TimeBlockPlanner.plannedTimeRange(allDay, istanbul))
    }

    @Test
    fun blocksForDay_ignoresDatedTaskWithOnlyDefaultReminderTime() {
        val task = Task(title = "Saatsiz", date = LocalDate.of(2026, 12, 10), categoryId = 1)
        assertTrue(TimeBlockPlanner.blocksForDay(listOf(task), date).isEmpty())
    }

    @Test
    fun blocksForDay_usesEstimatedMinutes() {
        val task = Task(
            title = "Blok",
            date = LocalDate.of(2026, 12, 10),
            categoryId = 1,
            planTime = LocalTime.of(10, 0),
            estimatedMinutes = 45,
            kind = LifeItemKind.TASK,
        )
        val blocks = TimeBlockPlanner.blocksForDay(listOf(task), date)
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
            planTime = LocalTime.of(14, 0),
            notificationTime = LocalTime.of(13, 30),
            kind = LifeItemKind.EVENT,
        )
        val blocks = TimeBlockPlanner.blocksForDay(listOf(event), date)
        assertEquals(LocalTime.of(14, 0), blocks.single().start)
        assertEquals(LocalTime.of(15, 0), blocks.single().end)
        val withoutNotification = TimeBlockPlanner.blocksForDay(listOf(event.copy(hasNotification = false)), date)
        assertEquals(LocalTime.of(14, 0), withoutNotification.single().start)
    }
}
