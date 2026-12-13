package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class QuietHoursCalculatorTest {

    private val zone = ZoneId.of("Europe/Istanbul")

    @Test
    fun contains_sameDayWindow() {
        val start = LocalTime.of(9, 0)
        val end = LocalTime.of(17, 0)
        assertTrue(QuietHoursCalculator.contains(LocalTime.of(12, 0), start, end))
        assertFalse(QuietHoursCalculator.contains(LocalTime.of(8, 59), start, end))
        assertFalse(QuietHoursCalculator.contains(LocalTime.of(17, 0), start, end))
    }

    @Test
    fun contains_overnightWindow() {
        val start = LocalTime.of(22, 0)
        val end = LocalTime.of(7, 0)
        assertTrue(QuietHoursCalculator.contains(LocalTime.of(23, 0), start, end))
        assertTrue(QuietHoursCalculator.contains(LocalTime.of(3, 0), start, end))
        assertFalse(QuietHoursCalculator.contains(LocalTime.of(12, 0), start, end))
        assertFalse(QuietHoursCalculator.contains(LocalTime.of(7, 0), start, end))
    }

    @Test
    fun deferIfNeeded_defersOvernightToMorning() {
        val now = LocalDate.of(2026, 3, 10)
            .atTime(23, 30)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val deferred = QuietHoursCalculator.deferIfNeeded(
            nowEpochMilli = now,
            enabled = true,
            start = LocalTime.of(22, 0),
            end = LocalTime.of(7, 0),
            zoneId = zone,
        )
        val expected = LocalDate.of(2026, 3, 11)
            .atTime(7, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        assertEquals(expected, deferred)
    }

    @Test
    fun deferIfNeeded_leavesOutsideQuietHoursUnchanged() {
        val now = LocalDate.of(2026, 3, 10)
            .atTime(12, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val deferred = QuietHoursCalculator.deferIfNeeded(
            nowEpochMilli = now,
            enabled = true,
            start = LocalTime.of(22, 0),
            end = LocalTime.of(7, 0),
            zoneId = zone,
        )
        assertEquals(now, deferred)
    }
}
