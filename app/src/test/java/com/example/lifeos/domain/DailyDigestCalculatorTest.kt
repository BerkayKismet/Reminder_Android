package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class DailyDigestCalculatorTest {

    private val zone = ZoneId.of("Europe/Istanbul")

    @Test
    fun nextTrigger_usesTodayWhenDigestTimeIsStillAhead() {
        val now = LocalDate.of(2026, 3, 10)
            .atTime(7, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val trigger = DailyDigestCalculator.nextTriggerEpochMilli(
            digestTime = LocalTime.of(8, 0),
            zoneId = zone,
            nowEpochMilli = now,
        )

        val expected = LocalDate.of(2026, 3, 10)
            .atTime(8, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        assertEquals(expected, trigger)
        assertEquals(
            LocalDate.of(2026, 3, 10),
            DailyDigestCalculator.nextOccurrenceDate(
                digestTime = LocalTime.of(8, 0),
                zoneId = zone,
                nowEpochMilli = now,
            ),
        )
    }

    @Test
    fun nextTrigger_rollsToTomorrowWhenDigestTimeHasPassed() {
        val now = LocalDate.of(2026, 3, 10)
            .atTime(9, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val trigger = DailyDigestCalculator.nextTriggerEpochMilli(
            digestTime = LocalTime.of(8, 0),
            zoneId = zone,
            nowEpochMilli = now,
        )

        val expected = LocalDate.of(2026, 3, 11)
            .atTime(8, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        assertEquals(expected, trigger)
        assertEquals(
            LocalDate.of(2026, 3, 11),
            DailyDigestCalculator.nextOccurrenceDate(
                digestTime = LocalTime.of(8, 0),
                zoneId = zone,
                nowEpochMilli = now,
            ),
        )
    }

    @Test
    fun nextTrigger_rollsForwardWhenNowEqualsDigestTime() {
        val now = LocalDate.of(2026, 3, 10)
            .atTime(8, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val trigger = DailyDigestCalculator.nextTriggerEpochMilli(
            digestTime = LocalTime.of(8, 0),
            zoneId = zone,
            nowEpochMilli = now,
        )

        val expected = LocalDate.of(2026, 3, 11)
            .atTime(8, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        assertEquals(expected, trigger)
    }
}
