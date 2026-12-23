package com.example.lifeos.domain

import com.example.lifeos.domain.model.JournalEntry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalArchiveRulesTest {
    private val older = JournalEntry(1, LocalDate.of(2022, 3, 13), "Çağrı ile yürüyüş")
    private val newer = JournalEntry(2, LocalDate.of(2026, 12, 10), "Yağmurlu bir gün")
    private val entries = listOf(older, newer)

    @Test
    fun searchFindsOlderEntryByTurkishTextAndKeepsItsDate() {
        val results = JournalArchiveRules.search(entries, "  cagri  ")
        assertEquals(listOf(older), results)
        assertEquals(LocalDate.of(2022, 3, 13), results.single().entryDate)
    }

    @Test
    fun searchAcceptsDisplayedAndIsoDates() {
        assertEquals(listOf(older), JournalArchiveRules.search(entries, "13.03.2022"))
        assertEquals(listOf(older), JournalArchiveRules.search(entries, "2022-03-13"))
    }

    @Test
    fun blankSearchListsNewestFirstAndUnmatchedSearchIsEmpty() {
        assertEquals(listOf(newer, older), JournalArchiveRules.search(entries, " "))
        assertTrue(JournalArchiveRules.search(entries, "deniz").isEmpty())
    }

    @Test
    fun templateUsesOnlyNonblankQuestionsInTheOriginalOrder() {
        assertEquals("Neler oldu?\n\nNe öğrendim?", JournalArchiveRules.templateBody(" Neler oldu?\n\n Ne öğrendim? "))
        assertEquals("", JournalArchiveRules.templateBody(" \n "))
    }

    @Test
    fun templateCanOnlyStartAnEmptyNewEntry() {
        assertTrue(JournalArchiveRules.canUseTemplate(0, ""))
        assertFalse(JournalArchiveRules.canUseTemplate(0, "Taslak"))
        assertFalse(JournalArchiveRules.canUseTemplate(older.id, ""))
    }
}
