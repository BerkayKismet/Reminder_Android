package com.example.lifeos.domain

import com.example.lifeos.domain.model.FocusPhase
import com.example.lifeos.domain.model.FocusSession

/**
 * X3 çalışma/mola döngüsü: N tur = N çalışma + (N−1) kısa mola.
 * Molayı atlamak görevi tamamlamaz; yalnızca sonraki çalışmaya veya bitişe geçer.
 */
object FocusCycleRules {
    val BREAK_PRESET_MINUTES: List<Int> = listOf(0, 3, 5, 10, 15)
    val ROUND_PRESETS: List<Int> = listOf(1, 2, 3, 4)
    const val DEFAULT_BREAK_MINUTES: Int = 5
    const val DEFAULT_ROUNDS: Int = 1
    const val MAX_ROUNDS: Int = 8

    fun resolveBreakMinutes(requested: Int?): Int =
        (requested ?: DEFAULT_BREAK_MINUTES).coerceIn(0, 60)

    fun resolveRounds(requested: Int?): Int =
        (requested ?: DEFAULT_ROUNDS).coerceIn(1, MAX_ROUNDS)

    fun createSession(
        taskId: Long,
        workMinutes: Int,
        breakMinutes: Int,
        rounds: Int,
        nowMillis: Long,
    ): FocusSession {
        val work = FocusSessionRules.resolveDurationMinutes(workMinutes, null)
        val breakMin = resolveBreakMinutes(breakMinutes)
        val totalRounds = resolveRounds(rounds)
        val duration = work * 60_000L
        return FocusSession(
            taskId = taskId,
            remainingWhenPausedMillis = duration,
            plannedDurationMillis = duration,
            phase = FocusPhase.WORK,
            workMinutes = work,
            breakMinutes = breakMin,
            totalRounds = totalRounds,
            currentRound = 1,
            accumulatedWorkMillis = 0L,
        ).resume(nowMillis)
    }

    /** Bu fazın kalan süresi bittiğinde sonraki adım. */
    fun advanceAfterPhaseEnd(session: FocusSession, nowMillis: Long): FocusCycleAdvance {
        return when (session.phase) {
            FocusPhase.WORK -> afterWorkEnds(session, nowMillis)
            FocusPhase.BREAK -> afterBreakEnds(session, nowMillis)
        }
    }

    /**
     * Molayı atla: görev tamamlanmaz.
     * Sonraki çalışma turuna geçer veya tüm turlar bittiyse [FocusCycleAdvance.AllDone].
     */
    fun skipBreak(session: FocusSession, nowMillis: Long): FocusCycleAdvance {
        if (session.phase != FocusPhase.BREAK) {
            return FocusCycleAdvance.Unchanged(session)
        }
        return startNextWorkOrDone(
            session = session,
            nowMillis = nowMillis,
            accumulatedWorkMillis = session.accumulatedWorkMillis,
        )
    }

    fun totalWorkMinutes(session: FocusSession, nowMillis: Long): Int {
        val currentWorkElapsed = if (session.phase == FocusPhase.WORK) {
            FocusHistoryRules.elapsedMillis(session, nowMillis)
        } else {
            0L
        }
        return ((session.accumulatedWorkMillis + currentWorkElapsed) / 60_000L)
            .toInt()
            .coerceAtLeast(0)
    }

    private fun afterWorkEnds(session: FocusSession, nowMillis: Long): FocusCycleAdvance {
        val accumulated = session.accumulatedWorkMillis + session.plannedDurationMillis
        val hasMoreRounds = session.currentRound < session.totalRounds
        if (hasMoreRounds && session.breakMinutes > 0) {
            val breakMs = session.breakMinutes * 60_000L
            return FocusCycleAdvance.Continue(
                FocusSession(
                    taskId = session.taskId,
                    remainingWhenPausedMillis = breakMs,
                    plannedDurationMillis = breakMs,
                    phase = FocusPhase.BREAK,
                    workMinutes = session.workMinutes,
                    breakMinutes = session.breakMinutes,
                    totalRounds = session.totalRounds,
                    currentRound = session.currentRound,
                    accumulatedWorkMillis = accumulated,
                ).resume(nowMillis),
            )
        }
        return startNextWorkOrDone(
            session = session,
            nowMillis = nowMillis,
            accumulatedWorkMillis = accumulated,
        )
    }

    private fun afterBreakEnds(session: FocusSession, nowMillis: Long): FocusCycleAdvance =
        startNextWorkOrDone(
            session = session,
            nowMillis = nowMillis,
            accumulatedWorkMillis = session.accumulatedWorkMillis,
        )

    private fun startNextWorkOrDone(
        session: FocusSession,
        nowMillis: Long,
        accumulatedWorkMillis: Long,
    ): FocusCycleAdvance {
        val nextRound = session.currentRound + 1
        if (nextRound > session.totalRounds) {
            return FocusCycleAdvance.AllDone(
                session = session.copy(
                    remainingWhenPausedMillis = 0L,
                    endsAtMillis = null,
                    plannedDurationMillis = 0L,
                    phase = FocusPhase.WORK,
                    accumulatedWorkMillis = accumulatedWorkMillis,
                ),
                totalWorkMillis = accumulatedWorkMillis,
            )
        }
        val workMs = session.workMinutes * 60_000L
        return FocusCycleAdvance.Continue(
            FocusSession(
                taskId = session.taskId,
                remainingWhenPausedMillis = workMs,
                plannedDurationMillis = workMs,
                phase = FocusPhase.WORK,
                workMinutes = session.workMinutes,
                breakMinutes = session.breakMinutes,
                totalRounds = session.totalRounds,
                currentRound = nextRound,
                accumulatedWorkMillis = accumulatedWorkMillis,
            ).resume(nowMillis),
        )
    }
}

sealed class FocusCycleAdvance {
    data class Continue(val session: FocusSession) : FocusCycleAdvance()
    data class AllDone(
        val session: FocusSession,
        val totalWorkMillis: Long,
    ) : FocusCycleAdvance()
    data class Unchanged(val session: FocusSession) : FocusCycleAdvance()
}
