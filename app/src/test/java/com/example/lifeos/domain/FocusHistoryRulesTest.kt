package com.example.lifeos.domain

import com.example.lifeos.domain.model.FocusSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusHistoryRulesTest {

    @Test
    fun elapsedMinutesRoundsDownAndIgnoresUnderOneMinute() {
        val session = FocusSession(
            taskId = 1L,
            remainingWhenPausedMillis = 10 * 60_000L,
            plannedDurationMillis = 25 * 60_000L,
        )
        assertEquals(15, FocusHistoryRules.elapsedMinutes(session, nowMillis = 0L))

        val almostOne = FocusSession(
            taskId = 1L,
            remainingWhenPausedMillis = 25 * 60_000L - 59_000L,
            plannedDurationMillis = 25 * 60_000L,
        )
        assertEquals(0, FocusHistoryRules.elapsedMinutes(almostOne, nowMillis = 0L))
        assertFalse(FocusHistoryRules.shouldOfferSave(0))
        assertTrue(FocusHistoryRules.shouldOfferSave(1))
    }

    @Test
    fun runningSessionElapsedUsesDeadline() {
        val session = FocusSession(
            taskId = 1L,
            remainingWhenPausedMillis = 25 * 60_000L,
            endsAtMillis = 100_000L + 25 * 60_000L,
            plannedDurationMillis = 25 * 60_000L,
        ).let {
            // resume at 100_000 with full remaining
            it
        }
        assertEquals(
            5,
            FocusHistoryRules.elapsedMinutes(session, nowMillis = 100_000L + 5 * 60_000L),
        )
    }

    @Test
    fun applyLoggedMinutesAccumulates() {
        assertEquals(40, FocusHistoryRules.applyLoggedMinutes(15, 25))
    }
}
