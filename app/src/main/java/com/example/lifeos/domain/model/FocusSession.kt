package com.example.lifeos.domain.model

data class FocusSession(
    val taskId: Long,
    val remainingWhenPausedMillis: Long,
    val endsAtMillis: Long? = null,
) {
    fun remainingMillis(nowMillis: Long): Long =
        endsAtMillis?.let { (it - nowMillis).coerceIn(0L, remainingWhenPausedMillis) }
            ?: remainingWhenPausedMillis

    fun pause(nowMillis: Long): FocusSession =
        copy(remainingWhenPausedMillis = remainingMillis(nowMillis), endsAtMillis = null)

    fun resume(nowMillis: Long): FocusSession =
        copy(endsAtMillis = nowMillis + remainingWhenPausedMillis)
}
