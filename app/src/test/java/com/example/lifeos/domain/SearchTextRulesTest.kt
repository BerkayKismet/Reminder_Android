package com.example.lifeos.domain

import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SearchTextRulesTest {

    @Test
    fun foldMapsTurkishDiacriticsToAscii() {
        assertEquals("cagri", SearchTextRules.fold("Çağrı"))
        assertEquals("cagri", SearchTextRules.fold("cagri"))
        assertEquals("istanbul", SearchTextRules.fold("İstanbul"))
    }

    @Test
    fun containsMatchesFoldedQueryAgainstAccentedTitle() {
        assertTrue(SearchTextRules.contains("Çağrı", "cagri"))
        assertTrue(SearchTextRules.contains("Çağrı", "ÇAĞRI"))
        assertFalse(SearchTextRules.contains("Çağrı", "xyz"))
    }

    @Test
    fun qualityPrefersExactOverFolded() {
        assertEquals(
            SearchTextRules.MatchQuality.EXACT_EQUALS,
            SearchTextRules.quality("Çağrı", "çağrı"),
        )
        assertEquals(
            SearchTextRules.MatchQuality.EXACT_CONTAINS,
            SearchTextRules.quality("Çağrı ara", "ağrı"),
        )
        assertEquals(
            SearchTextRules.MatchQuality.FOLDED_CONTAINS,
            SearchTextRules.quality("Çağrı", "cagri"),
        )
    }

    @Test
    fun matchesTaskUsesTitleDescriptionSubtasksAndTags() {
        val task = Task(
            id = 1,
            title = "Alışveriş",
            description = "",
            date = LocalDate.of(2026, 4, 1),
            categoryId = 1,
            subtasks = listOf(SubTask("s1", "Süt al")),
            tags = listOf("market"),
        )
        assertTrue(SearchTextRules.matchesTask(task, "sut"))
        assertTrue(SearchTextRules.matchesTask(task, "market"))
        assertFalse(SearchTextRules.matchesTask(task, "xyz"))
    }
}
