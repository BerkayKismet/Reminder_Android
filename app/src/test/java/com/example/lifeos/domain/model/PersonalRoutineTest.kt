package com.example.lifeos.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersonalRoutineTest {
    private val today = LocalDate.of(2026, 12, 22)
    private val routine = PersonalRoutine(
        name = "Sabah",
        steps = listOf(PersonalRoutineStep("Su iç", 2), PersonalRoutineStep("Esne", 6)),
    )

    @Test
    fun resumesAtNextStepAfterCompletionAndStopsAtTheEnd() {
        val started = requireNotNull(routine.advance(today, RoutineStepOutcome.COMPLETED))
        val next = started.steps[started.outcomesOn(today).size]
        assertEquals(PersonalRoutineStep("Esne", 6), next)

        val finished = requireNotNull(started.advance(today, RoutineStepOutcome.COMPLETED))
        assertEquals(2, finished.outcomesOn(today).size)
        assertNull(finished.advance(today, RoutineStepOutcome.SKIPPED))
    }

    @Test
    fun skippedStepIsAvailableAgainTomorrowInTheSameOrder() {
        val skipped = requireNotNull(routine.advance(today, RoutineStepOutcome.SKIPPED))
        assertEquals(listOf(RoutineStepOutcome.SKIPPED), skipped.outcomesOn(today))

        val tomorrow = today.plusDays(1)
        assertEquals(emptyList<RoutineStepOutcome>(), skipped.outcomesOn(tomorrow))
        assertEquals(routine.steps, skipped.steps)
        val resumed = requireNotNull(skipped.advance(tomorrow, RoutineStepOutcome.COMPLETED))
        assertEquals(listOf(RoutineStepOutcome.COMPLETED), resumed.outcomesOn(tomorrow))
    }
}
