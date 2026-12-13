package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RoutineSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class BuiltInRoutinesTest {

    @Test
    fun morningAndEveningSlotsAreDistinct() {
        assertEquals(RoutineSlot.MORNING, BuiltInRoutines.morning.slot)
        assertEquals(RoutineSlot.EVENING, BuiltInRoutines.evening.slot)
        assertEquals(2, BuiltInRoutines.all.size)
        assertEquals(BuiltInRoutines.bySlot(RoutineSlot.MORNING), BuiltInRoutines.morning)
        assertEquals(BuiltInRoutines.bySlot(RoutineSlot.EVENING), BuiltInRoutines.evening)
    }

    @Test
    fun morningHasExpectedDefaults() {
        val morning = BuiltInRoutines.morning
        assertEquals(LocalTime.of(7, 30), morning.defaultNotificationTime)
        assertEquals("Kişisel", morning.preferredAreaName)
        assertEquals(3, morning.items.size)
        assertTrue(morning.items.any { it.kind == LifeItemKind.HABIT && it.title == "Su iç" })
        assertTrue(morning.items.any { it.kind == LifeItemKind.TASK })
    }

    @Test
    fun eveningIncludesNoteItem() {
        val evening = BuiltInRoutines.evening
        assertEquals(LocalTime.of(21, 0), evening.defaultNotificationTime)
        assertTrue(evening.items.any { it.kind == LifeItemKind.NOTE })
    }
}
