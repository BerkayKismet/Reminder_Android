package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class QuickAddParseFeedbackTest {

    private val today = LocalDate.of(2026, 3, 10)

    @Test
    fun preview_withCues_exposesDateTimeKind() {
        val summary = QuickAddParseSummary.preview("yarın 15:00 doktor", today)

        assertTrue(summary.hasCues)
        assertFalse(summary.usedDateFallback)
        assertEquals(today.plusDays(1), summary.date)
        assertEquals(LocalTime.of(15, 0), summary.time)
        assertEquals("doktor", summary.title)
        assertTrue(summary.summaryLine().contains("doktor"))
    }

    @Test
    fun preview_plainTitle_marksDateFallback() {
        val summary = QuickAddParseSummary.preview("sadece başlık", today)

        assertFalse(summary.hasCues)
        assertTrue(summary.usedDateFallback)
        assertEquals("sadece başlık", summary.title)
    }

    @Test
    fun preview_habitCue_setsKind() {
        val summary = QuickAddParseSummary.preview("alışkanlık su", today)

        assertTrue(summary.hasCues)
        assertEquals(LifeItemKind.HABIT, summary.kind)
        assertEquals("su", summary.title)
    }

    @Test
    fun preview_swimPhrase_showsWeekdaysTimeDurationBeforeSave() {
        val summary = QuickAddParseSummary.preview(
            "Her salı ve perşembe 18.30 yüzme 45 dk",
            today,
        )

        assertTrue(summary.hasCues)
        assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY), summary.weekDays)
        assertTrue(summary.isRecurring)
        assertEquals(LocalTime.of(18, 30), summary.time)
        assertEquals(45, summary.durationMinutes)
        assertEquals("yüzme", summary.title)

        val chips = summary.cueChips()
        val labels = chips.map { it.label }
        assertTrue(labels.any { it.contains("Sal") && it.contains("Per") })
        assertTrue(labels.any { it.contains("18:30") })
        assertTrue(labels.any { it.contains("45") })
        assertTrue(chips.any { it.kind == QuickAddCueKind.WEEKDAYS && it.dismissible })
        assertTrue(chips.any { it.kind == QuickAddCueKind.DURATION && it.dismissible })
    }

    @Test
    fun preview_dismissWeekdays_returnsPhraseToTitle() {
        val summary = QuickAddParseSummary.preview(
            raw = "Her salı ve perşembe 18.30 yüzme 45 dk",
            today = today,
            ignoredKinds = setOf(QuickAddCueKind.WEEKDAYS),
        )

        assertTrue(summary.weekDays.isEmpty())
        assertTrue(summary.title.contains("salı", ignoreCase = true) ||
            summary.title.contains("sali", ignoreCase = true))
        assertEquals(LocalTime.of(18, 30), summary.time)
        assertEquals(45, summary.durationMinutes)
        assertFalse(summary.cueChips().any { it.kind == QuickAddCueKind.WEEKDAYS })
    }
}
