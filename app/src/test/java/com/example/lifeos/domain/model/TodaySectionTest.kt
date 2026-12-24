package com.example.lifeos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TodaySectionTest {
    @Test
    fun missingOrUnusablePreferenceRestoresDefaultOrder() {
        assertEquals(TodaySection.defaultOrder, TodaySection.decodeOrder(null))
        assertEquals(TodaySection.defaultOrder, TodaySection.decodeOrder("unknown,"))
    }

    @Test
    fun reorderedSectionsKeepTheirOrderAfterDecoding() {
        val order = TodaySection.defaultOrder.reversed()

        assertEquals(order, TodaySection.decodeOrder(TodaySection.encodeOrder(order)))
    }

    @Test
    fun olderPreferenceKeepsItsOrderAndIncludesEveryCurrentSectionOnce() {
        val first = listOf(TodaySection.HABITS, TodaySection.OVERDUE)
        val decoded = TodaySection.decodeOrder("HABITS,unknown,HABITS,OVERDUE")

        assertEquals(first + (TodaySection.defaultOrder - first.toSet()), decoded)
    }
}
