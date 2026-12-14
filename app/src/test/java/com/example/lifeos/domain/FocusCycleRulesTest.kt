package com.example.lifeos.domain

import com.example.lifeos.domain.model.FocusPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusCycleRulesTest {

    @Test
    fun createSessionStartsWorkWithResolvedDurations() {
        val session = FocusCycleRules.createSession(
            taskId = 7L,
            workMinutes = 25,
            breakMinutes = 5,
            rounds = 3,
            nowMillis = 1_000L,
        )
        assertEquals(FocusPhase.WORK, session.phase)
        assertEquals(25, session.workMinutes)
        assertEquals(5, session.breakMinutes)
        assertEquals(3, session.totalRounds)
        assertEquals(1, session.currentRound)
        assertEquals(25 * 60_000L, session.plannedDurationMillis)
        assertEquals(1_000L + 25 * 60_000L, session.endsAtMillis)
    }

    @Test
    fun afterWorkStartsBreakWhenMoreRoundsRemain() {
        val session = FocusCycleRules.createSession(
            taskId = 1L,
            workMinutes = 25,
            breakMinutes = 5,
            rounds = 2,
            nowMillis = 0L,
        )
        val next = FocusCycleRules.advanceAfterPhaseEnd(session, nowMillis = 25 * 60_000L)
        assertTrue(next is FocusCycleAdvance.Continue)
        val breakSession = (next as FocusCycleAdvance.Continue).session
        assertEquals(FocusPhase.BREAK, breakSession.phase)
        assertEquals(1, breakSession.currentRound)
        assertEquals(25 * 60_000L, breakSession.accumulatedWorkMillis)
        assertEquals(5 * 60_000L, breakSession.plannedDurationMillis)
    }

    @Test
    fun skipBreakDoesNotCompleteAndStartsNextWork() {
        val work = FocusCycleRules.createSession(
            taskId = 1L,
            workMinutes = 25,
            breakMinutes = 5,
            rounds = 2,
            nowMillis = 0L,
        )
        val onBreak = (FocusCycleRules.advanceAfterPhaseEnd(work, 25 * 60_000L)
            as FocusCycleAdvance.Continue).session
        assertEquals(FocusPhase.BREAK, onBreak.phase)

        val skipped = FocusCycleRules.skipBreak(onBreak, nowMillis = 30 * 60_000L)
        assertTrue(skipped is FocusCycleAdvance.Continue)
        val nextWork = (skipped as FocusCycleAdvance.Continue).session
        assertEquals(FocusPhase.WORK, nextWork.phase)
        assertEquals(2, nextWork.currentRound)
        assertEquals(25 * 60_000L, nextWork.accumulatedWorkMillis)
        // Molayı atlamak görevi tamamlamaz — yalnızca sonraki çalışmaya geçer.
        assertFalse(nextWork.phase == FocusPhase.BREAK && nextWork.currentRound > nextWork.totalRounds)
    }

    @Test
    fun lastWorkWithoutTrailingBreakFinishesAllRounds() {
        val session = FocusCycleRules.createSession(
            taskId = 1L,
            workMinutes = 15,
            breakMinutes = 5,
            rounds = 1,
            nowMillis = 0L,
        )
        val done = FocusCycleRules.advanceAfterPhaseEnd(session, nowMillis = 15 * 60_000L)
        assertTrue(done is FocusCycleAdvance.AllDone)
        val allDone = done as FocusCycleAdvance.AllDone
        assertEquals(15 * 60_000L, allDone.totalWorkMillis)
        assertEquals(15 * 60_000L, allDone.session.accumulatedWorkMillis)
    }

    @Test
    fun zeroBreakSkipsStraightToNextWorkRound() {
        val session = FocusCycleRules.createSession(
            taskId = 1L,
            workMinutes = 10,
            breakMinutes = 0,
            rounds = 2,
            nowMillis = 0L,
        )
        val next = FocusCycleRules.advanceAfterPhaseEnd(session, nowMillis = 10 * 60_000L)
        assertTrue(next is FocusCycleAdvance.Continue)
        val roundTwo = (next as FocusCycleAdvance.Continue).session
        assertEquals(FocusPhase.WORK, roundTwo.phase)
        assertEquals(2, roundTwo.currentRound)
        assertEquals(10 * 60_000L, roundTwo.accumulatedWorkMillis)
    }

    @Test
    fun afterBreakStartsNextWorkThenAllDone() {
        val work1 = FocusCycleRules.createSession(
            taskId = 1L,
            workMinutes = 25,
            breakMinutes = 5,
            rounds = 2,
            nowMillis = 0L,
        )
        val breakPhase = (FocusCycleRules.advanceAfterPhaseEnd(work1, 25 * 60_000L)
            as FocusCycleAdvance.Continue).session
        val work2 = (FocusCycleRules.advanceAfterPhaseEnd(breakPhase, 30 * 60_000L)
            as FocusCycleAdvance.Continue).session
        assertEquals(FocusPhase.WORK, work2.phase)
        assertEquals(2, work2.currentRound)

        val done = FocusCycleRules.advanceAfterPhaseEnd(work2, 55 * 60_000L)
        assertTrue(done is FocusCycleAdvance.AllDone)
        assertEquals(50 * 60_000L, (done as FocusCycleAdvance.AllDone).totalWorkMillis)
    }

    @Test
    fun totalWorkMinutesIgnoresBreakElapsed() {
        val work = FocusCycleRules.createSession(
            taskId = 1L,
            workMinutes = 25,
            breakMinutes = 5,
            rounds = 2,
            nowMillis = 0L,
        )
        val onBreak = (FocusCycleRules.advanceAfterPhaseEnd(work, 25 * 60_000L)
            as FocusCycleAdvance.Continue).session
        // Mola sırasında 2 dk geçmiş olsa bile yalnız çalışma dakikası sayılır.
        assertEquals(
            25,
            FocusCycleRules.totalWorkMinutes(onBreak, nowMillis = 25 * 60_000L + 2 * 60_000L),
        )
    }
}
