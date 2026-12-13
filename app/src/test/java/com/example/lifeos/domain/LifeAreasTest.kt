package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeAreasTest {
    @Test
    fun missingSeeds_returnsAllWhenEmpty() {
        val missing = LifeAreas.missingSeeds(emptySet())
        assertEquals(LifeAreas.DEFAULT_SEEDS.size, missing.size)
    }

    @Test
    fun missingSeeds_skipsExistingNamesCaseInsensitive() {
        val missing = LifeAreas.missingSeeds(setOf("iş", "EV"))
        assertTrue(missing.none { it.name.equals("İş", ignoreCase = true) })
        assertTrue(missing.none { it.name.equals("Ev", ignoreCase = true) })
        assertEquals(LifeAreas.DEFAULT_SEEDS.size - 2, missing.size)
    }
}
