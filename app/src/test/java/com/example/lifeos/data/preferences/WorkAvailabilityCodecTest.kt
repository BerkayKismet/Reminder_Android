package com.example.lifeos.data.preferences

import com.example.lifeos.domain.WorkAvailability
import com.example.lifeos.domain.WorkDay
import com.example.lifeos.domain.WorkWindow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WorkAvailabilityCodecTest {
    @Test
    fun roundTripPreservesClosedDayAndDatedException() {
        val rules = mapOf(
            WorkDay.Weekly(DayOfWeek.SUNDAY) to emptyList(),
            WorkDay.Exception(LocalDate.of(2026, 12, 20)) to listOf(WorkWindow(600, 660)),
        )

        assertEquals(WorkAvailability(rules), WorkAvailabilityCodec.decode(WorkAvailabilityCodec.encode(rules)))
        assertEquals(WorkAvailability(), WorkAvailabilityCodec.decode(emptySet()))
    }

    @Test
    fun malformedRuleDoesNotDropOtherDays() {
        val sunday = WorkDay.Weekly(DayOfWeek.SUNDAY)
        assertEquals(
            WorkAvailability(mapOf(sunday to emptyList())),
            WorkAvailabilityCodec.decode(setOf("SUNDAY=", "MONDAY=600-700,650-750", "BAD=540-600")),
        )
    }
}
