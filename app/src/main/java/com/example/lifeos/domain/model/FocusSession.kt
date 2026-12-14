package com.example.lifeos.domain.model

enum class FocusPhase {
    WORK,
    BREAK,
}

data class FocusSession(
    val taskId: Long,
    val remainingWhenPausedMillis: Long,
    val endsAtMillis: Long? = null,
    /** Bu fazın başlangıçtaki süresi; elapsed = planned − remaining. */
    val plannedDurationMillis: Long = remainingWhenPausedMillis,
    val phase: FocusPhase = FocusPhase.WORK,
    val workMinutes: Int = 25,
    val breakMinutes: Int = 0,
    val totalRounds: Int = 1,
    /** 1 tabanlı tur; mola her zaman currentRound çalışmasından sonra gelir. */
    val currentRound: Int = 1,
    /** Önceki çalışma turlarından biriken süre (mola hariç). */
    val accumulatedWorkMillis: Long = 0L,
) {
    fun remainingMillis(nowMillis: Long): Long =
        endsAtMillis?.let { (it - nowMillis).coerceIn(0L, remainingWhenPausedMillis) }
            ?: remainingWhenPausedMillis

    fun pause(nowMillis: Long): FocusSession =
        copy(remainingWhenPausedMillis = remainingMillis(nowMillis), endsAtMillis = null)

    fun resume(nowMillis: Long): FocusSession =
        copy(endsAtMillis = nowMillis + remainingWhenPausedMillis)
}
