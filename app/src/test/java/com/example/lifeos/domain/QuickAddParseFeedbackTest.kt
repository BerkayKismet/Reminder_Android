package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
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
}
