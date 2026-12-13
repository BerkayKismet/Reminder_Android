package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class NotificationTriggerCalculatorTest {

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
