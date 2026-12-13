package com.example.lifeos.domain

import com.example.lifeos.domain.model.SharedListTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedListTemplatesTest {

    @Test
    fun shopping_hasItems() {
        val titles = SharedListTemplates.defaultTurkishTitles(SharedListTemplate.SHOPPING)
        assertTrue(titles.size >= 3)
        assertTrue(titles.any { it.contains("Süt", ignoreCase = true) })
    }

    @Test
    fun checklist_hasItems() {
        val titles = SharedListTemplates.defaultTurkishTitles(SharedListTemplate.CHECKLIST)
        assertEquals(4, titles.size)
    }

    @Test
    fun none_isEmpty() {
        assertTrue(SharedListTemplates.defaultTurkishTitles(SharedListTemplate.NONE).isEmpty())
    }
}
