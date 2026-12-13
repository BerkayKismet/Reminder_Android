package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderOffsetsTest {

    @Test
    fun normalize_emptyBecomesAtTimeOnly() {
        assertEquals(listOf(0), ReminderOffsets.normalize(emptyList()))
    }

    @Test
    fun normalize_dedupesSortsAndClampsNegatives() {
        assertEquals(
            listOf(0, 5, 15),
            ReminderOffsets.normalize(listOf(15, -3, 5, 5, 0)),
        )
    }

    @Test
    fun fromLegacyMinutes_wrapsSingleOffset() {
        assertEquals(listOf(30), ReminderOffsets.fromLegacyMinutes(30))
        assertEquals(listOf(0), ReminderOffsets.fromLegacyMinutes(-10))
    }

    @Test
    fun normalize_truncatesBeyondMaxCount() {
        assertEquals(
            listOf(0, 5, 15, 30, 60),
            ReminderOffsets.normalize(listOf(0, 5, 15, 30, 60, 120, 180)),
        )
    }
}
