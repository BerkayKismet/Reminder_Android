package com.example.lifeos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusSessionTest {
    @Test
    fun runningSessionUsesItsDeadlineAfterAnInterruption() {
        val session = FocusSession(
            taskId = 1,
            remainingWhenPausedMillis = 60_000,
            plannedDurationMillis = 60_000,
        ).resume(10_000)

        assertEquals(35_000L, session.remainingMillis(35_000))
        assertEquals(0L, session.remainingMillis(75_000))
        assertEquals(60_000L, session.plannedDurationMillis)
    }

    @Test
    fun pausedTimeDoesNotCountAndResumeUsesOnlyTheRemainingDuration() {
        val paused = FocusSession(
            taskId = 1,
            remainingWhenPausedMillis = 60_000,
            plannedDurationMillis = 60_000,
        )
            .resume(10_000)
            .pause(27_250)

        assertEquals(42_750L, paused.remainingMillis(80_000))
        assertEquals(37_750L, paused.resume(80_000).remainingMillis(85_000))
        assertEquals(60_000L, paused.plannedDurationMillis)
    }
}
