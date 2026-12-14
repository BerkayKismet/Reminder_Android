package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class FlexibleRepeatRulesTest {

    @Test
    fun nextOnOrAfter_sameDay() {
        val tuesday = LocalDate.of(2026, 3, 10)
        assertEquals(
            tuesday,
            FlexibleRepeatRules.nextOnOrAfter(tuesday, setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)),
        )
    }

    @Test
    fun nextOnOrAfter_laterInWeek() {
        val wednesday = LocalDate.of(2026, 3, 11)
        assertEquals(
            LocalDate.of(2026, 3, 12),
            FlexibleRepeatRules.nextOnOrAfter(
                wednesday,
                setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
            ),
        )
    }

    @Test
    fun maskRoundTrip() {
        val days = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)
        val mask = FlexibleRepeatRules.toMask(days)
        assertEquals(days, FlexibleRepeatRules.fromMask(mask))
    }

    @Test
    fun occursOnMaskedWeekdays_sameWeekOtherDay() {
        val anchor = LocalDate.of(2026, 3, 10) // Salı
        val mask = FlexibleRepeatRules.toMask(setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY))
        assertTrue(
            FlexibleRepeatRules.occursOnMaskedWeekdays(
                anchorDate = anchor,
                weekDaysMask = mask,
                intervalWeeks = 1,
                targetDate = LocalDate.of(2026, 3, 12), // Perşembe
            ),
        )
        assertFalse(
            FlexibleRepeatRules.occursOnMaskedWeekdays(
                anchorDate = anchor,
                weekDaysMask = mask,
                intervalWeeks = 1,
                targetDate = LocalDate.of(2026, 3, 11), // Çarşamba
            ),
        )
    }

    @Test
    fun chipLabel_recurring() {
        val label = FlexibleRepeatRules.chipLabel(
            days = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
            recurring = true,
        )
        assertTrue(label.startsWith("Her "))
        assertTrue(label.contains("Sal"))
        assertTrue(label.contains("Per"))
    }
}
