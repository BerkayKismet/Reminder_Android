package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class NotificationTriggerCalculatorTest {

    @Test
    fun previewShowsPastOffsetAndEffectiveTimesUsingTheDeviceQuietHours() {
        val date = LocalDate.of(2026, 12, 18)
        val zone = ZoneId.of("Europe/Istanbul")
        val preferences = UserPreferences(
            quietHoursEnabled = true,
            quietHoursWeekendEnd = LocalTime.of(9, 0),
        )
        fun preview(time: LocalTime) = NotificationTriggerCalculator.preview(
            dates = sequenceOf(date, date.plusDays(1)),
            time = time,
            offsets = listOf(0, 60),
            nowMillis = Instant.parse("2026-12-18T19:00:00Z").toEpochMilli(),
            preferences = preferences,
            scheduleZone = ZoneOffset.UTC,
            deviceZone = zone,
        )
        val initial = preview(LocalTime.of(20, 0))
        assertEquals(listOf(Instant.parse("2026-12-18T19:00:00Z").toEpochMilli()), initial.past)
        assertEquals(
            listOf("2026-12-19T04:00:00Z", "2026-12-20T06:00:00Z", "2026-12-20T06:00:00Z"),
            initial.upcoming.map { Instant.ofEpochMilli(it.deliveryMillis).toString() },
        )
        val corrected = preview(LocalTime.of(21, 0))
        assertTrue(corrected.past.isEmpty())
        assertEquals(4, corrected.upcoming.size)
    }


    @Test
    fun travelMovesLocalRoutineButKeepsMeetingInstant() {
        val routine = Task(
            title = "Routine", categoryId = 1, date = LocalDate.of(2026, 7, 1),
            notificationTime = LocalTime.of(9, 0),
        )
        val meeting = routine.copy(scheduleZoneId = "America/New_York")
        val istanbul = ZoneId.of("Europe/Istanbul")
        val london = ZoneId.of("Europe/London")

        fun trigger(task: Task, deviceZone: ZoneId): Instant = Instant.ofEpochMilli(
            NotificationTriggerCalculator.toEpochMilli(
                requireNotNull(task.date), task.notificationTime, 0, task.scheduleZone(deviceZone),
            ),
        )

        assertEquals(Instant.parse("2026-07-01T06:00:00Z"), trigger(routine, istanbul))
        assertEquals(Instant.parse("2026-07-01T08:00:00Z"), trigger(routine, london))
        assertEquals(Instant.parse("2026-07-01T13:00:00Z"), trigger(meeting, istanbul))
        assertEquals(trigger(meeting, istanbul), trigger(meeting, london))
    }

    @Test
    fun gapCorrectionAgreesWithTriggerAndKeepsLeadTime() {
        val berlin = ZoneId.of("Europe/Berlin")
        val requested = LocalDate.of(2026, 3, 29).atTime(2, 30)
        assertEquals(requested.plusHours(1), daylightSavingCorrection(requested, berlin))
        assertEquals(null, daylightSavingCorrection(requested.plusDays(1), berlin))
        val trigger = NotificationTriggerCalculator.toEpochMilli(requested.toLocalDate(), requested.toLocalTime(), 45, berlin)
        assertEquals(Instant.parse("2026-03-29T00:45:00Z").toEpochMilli(), trigger)
    }

    @Test
    fun triggerUsesNotificationTimeInZone() {
        val millis = NotificationTriggerCalculator.toEpochMilli(
            date = LocalDate.of(2026, 3, 10),
            notificationTime = LocalTime.of(9, 30),
            remindBeforeMinutes = 0,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(
            LocalDate.of(2026, 3, 10)
                .atTime(LocalTime.of(9, 30))
                .toInstant(ZoneOffset.UTC)
                .toEpochMilli(),
            millis
        )
    }

    @Test
    fun remindBeforeShiftsTriggerEarlier() {
        val millis = NotificationTriggerCalculator.toEpochMilli(
            date = LocalDate.of(2026, 3, 10),
            notificationTime = LocalTime.of(10, 0),
            remindBeforeMinutes = 15,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(
            LocalDate.of(2026, 3, 10)
                .atTime(LocalTime.of(9, 45))
                .toInstant(ZoneOffset.UTC)
                .toEpochMilli(),
            millis
        )
    }

    @Test
    fun isInFutureComparesAgainstNow() {
        assertTrue(NotificationTriggerCalculator.isInFuture(200L, 100L))
        assertFalse(NotificationTriggerCalculator.isInFuture(100L, 100L))
        assertFalse(NotificationTriggerCalculator.isInFuture(50L, 100L))
    }
}
