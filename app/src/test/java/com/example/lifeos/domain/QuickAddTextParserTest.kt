package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class QuickAddTextParserTest {

    private val today = LocalDate.of(2026, 3, 10) // Salı

    @Test
    fun parsesTomorrowWithTime() {
        val result = QuickAddTextParser.parse("yarın 15:00 doktor", today)
        assertEquals("doktor", result.title)
        assertEquals(today.plusDays(1), result.date)
        assertEquals(LocalTime.of(15, 0), result.time)
    }

    @Test
    fun parsesTodayWithDottedTime() {
        val result = QuickAddTextParser.parse("bugün 9.30 toplantı", today)
        assertEquals("toplantı", result.title)
        assertEquals(today, result.date)
        assertEquals(LocalTime.of(9, 30), result.time)
    }

    @Test
    fun parsesWeekdayWithoutTime() {
        val result = QuickAddTextParser.parse("cuma ilaç", today)
        assertEquals("ilaç", result.title)
        assertEquals(LocalDate.of(2026, 3, 13), result.date)
        assertEquals(setOf(DayOfWeek.FRIDAY), result.weekDays)
        assertNull(result.time)
        assertFalse(result.isRecurring)
    }

    @Test
    fun parsesRelativeHours() {
        val result = QuickAddTextParser.parse("2 saat sonra ara", today)
        assertEquals("ara", result.title)
        assertEquals(2L, result.relativeHours)
        assertEquals(today, result.date)
    }

    @Test
    fun keepsPlainTitleWhenNoCue() {
        val result = QuickAddTextParser.parse("sadece başlık", today)
        assertEquals("sadece başlık", result.title)
        assertNull(result.date)
        assertNull(result.time)
        assertNull(result.relativeHours)
        assertNull(result.kind)
    }

    @Test
    fun parsesNotePrefix() {
        val result = QuickAddTextParser.parse("not: proje fikri", today)
        assertEquals(LifeItemKind.NOTE, result.kind)
        assertEquals("proje fikri", result.title)
    }

    @Test
    fun parsesHabitCue() {
        val result = QuickAddTextParser.parse("alışkanlık su iç", today)
        assertEquals(LifeItemKind.HABIT, result.kind)
        assertEquals("su iç", result.title)
    }

    @Test
    fun parsesEventCueRandevu() {
        val result = QuickAddTextParser.parse("randevu dişçi", today)
        assertEquals(LifeItemKind.EVENT, result.kind)
        assertEquals("dişçi", result.title)
    }

    @Test
    fun parsesHomeArriveContext() {
        val result = QuickAddTextParser.parse("eve gelince süt al", today)
        assertEquals(LifeItemKind.REMINDER, result.kind)
        assertEquals(ContextTriggerType.ARRIVE, result.contextTrigger)
        assertEquals(SavedPlaceKeys.HOME, result.placeKey)
        assertEquals("süt al", result.title)
    }

    @Test
    fun parsesPersonMention() {
        val result = QuickAddTextParser.parse("@anne yarın ara", today)
        assertEquals("anne", result.personMention)
        assertEquals("ara", result.title)
        assertEquals(today.plusDays(1), result.date)
    }

    @Test
    fun parsesRecurringWeekdaysTimeAndDuration() {
        val result = QuickAddTextParser.parse(
            "Her salı ve perşembe 18.30 yüzme 45 dk",
            today,
        )
        assertEquals("yüzme", result.title)
        assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY), result.weekDays)
        assertTrue(result.isRecurring)
        assertEquals(LocalTime.of(18, 30), result.time)
        assertEquals(45, result.durationMinutes)
        assertEquals(today, result.date) // salı = today
    }

    @Test
    fun ignoringWeekdaysKeepsDayNamesInTitle() {
        val result = QuickAddTextParser.parse(
            raw = "Her salı ve perşembe 18.30 yüzme 45 dk",
            today = today,
            ignoredKinds = setOf(QuickAddCueKind.WEEKDAYS),
        )
        assertTrue(result.title.lowercase().contains("salı") || result.title.lowercase().contains("sali"))
        assertTrue(result.weekDays.isEmpty())
        assertFalse(result.isRecurring)
        assertEquals(LocalTime.of(18, 30), result.time)
        assertEquals(45, result.durationMinutes)
    }

    @Test
    fun ignoringDurationKeepsDurationPhraseInTitle() {
        val result = QuickAddTextParser.parse(
            raw = "yüzme 45 dk",
            today = today,
            ignoredKinds = setOf(QuickAddCueKind.DURATION),
        )
        assertTrue(result.title.contains("45"))
        assertNull(result.durationMinutes)
    }

    @Test
    fun bareHoursWithoutSonraIsDuration() {
        val result = QuickAddTextParser.parse("toplantı 2 saat", today)
        assertEquals("toplantı", result.title)
        assertEquals(120, result.durationMinutes)
        assertNull(result.relativeHours)
    }
}
