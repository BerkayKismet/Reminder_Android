package com.example.lifeos.domain

import com.example.lifeos.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class QuietHoursCalculatorTest {

    private val zone = ZoneId.of("Europe/Istanbul")
    private val friday = LocalDate.of(2026, 12, 18)

    @Test
    fun overnightUsesTheDayItStartsOnAndStopsAtTheEnd() {
        val preferences = UserPreferences(
            quietHoursEnabled = true,
            quietHoursWeekendStart = LocalTime.of(23, 0),
            quietHoursWeekendEnd = LocalTime.of(9, 0),
        )
        val saturday = friday.plusDays(1)
        val sunday = friday.plusDays(2)
        val monday = friday.plusDays(3)
        fun deferred(day: LocalDate, hour: Int) =
            QuietHoursCalculator.deferIfNeeded(millis(day, hour), preferences, zone)

        assertEquals(millis(saturday, 7), deferred(saturday, 6))
        assertEquals(millis(saturday, 7), deferred(saturday, 7))
        assertEquals(millis(sunday, 9), deferred(saturday, 23))
        assertEquals(millis(monday, 9), deferred(monday, 8))
        assertEquals(millis(monday, 9), deferred(monday, 9))
    }

    @Test
    fun overlappingFridayAndSaturdayWindowsReleaseWhenBothEnd() {
        val preferences = UserPreferences(
            quietHoursEnabled = true,
            quietHoursWeekendStart = LocalTime.of(6, 0),
            quietHoursWeekendEnd = LocalTime.of(10, 0),
        )
        val saturday = friday.plusDays(1)
        assertEquals(
            millis(saturday, 10),
            QuietHoursCalculator.deferIfNeeded(millis(friday, 23), preferences, zone),
        )
        assertEquals(
            millis(friday, 23),
            QuietHoursCalculator.deferIfNeeded(millis(friday, 23), preferences.copy(quietHoursEnabled = false), zone),
        )
    }

    @Test
    fun matchingWeekendTimesDoNotStartANewWindow() {
        val preferences = UserPreferences(
            quietHoursEnabled = true,
            quietHoursWeekendStart = LocalTime.MIDNIGHT,
            quietHoursWeekendEnd = LocalTime.MIDNIGHT,
        )
        val saturday = friday.plusDays(1)
        assertEquals(
            millis(saturday, 7),
            QuietHoursCalculator.deferIfNeeded(millis(saturday, 3), preferences, zone),
        )
        assertEquals(
            millis(saturday, 23),
            QuietHoursCalculator.deferIfNeeded(millis(saturday, 23), preferences, zone),
        )
    }

    private fun millis(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()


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
