package com.example.lifeos.ui.screens

import com.example.lifeos.domain.WorkWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkAvailabilityInputTest {
    @Test
    fun acceptsTwoRangesAndAnExplicitlyClosedDay() {
        assertEquals(listOf(WorkWindow(540, 720), WorkWindow(780, 1020)), parseWorkWindows("09:00-12:00\n13:00-17:00"))
        assertEquals(emptyList<WorkWindow>(), parseWorkWindows(" \n"))
    }

    @Test
    fun rejectsOverlapsAndInvalidTimes() {
        assertNull(parseWorkWindows("09:00-12:00\n11:00-14:00"))
        assertNull(parseWorkWindows("17:00-09:00"))
        assertNull(parseWorkWindows("23:00-24:01"))
        assertEquals(listOf(WorkWindow(1380, 1440)), parseWorkWindows("23:00-24:00"))
    }
}
