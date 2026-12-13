package com.example.lifeos.domain

import java.util.concurrent.TimeUnit

enum class BackupFreshnessStatus {
    NEVER,
    FRESH,
    STALE,
}

/**
 * Yerel JSON/şifreli yedek tazeliği. ICS-only veya sync bunu güncellemez.
 */
object BackupFreshness {
    const val STALE_AFTER_DAYS: Long = 14L
    const val POSTPONE_DAYS: Long = 3L
    const val MUTE_DAYS: Long = 30L

    fun status(
        lastBackupAtEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): BackupFreshnessStatus {
        val last = lastBackupAtEpochMillis?.takeIf { it > 0L }
            ?: return BackupFreshnessStatus.NEVER
        val ageMs = (nowEpochMillis - last).coerceAtLeast(0L)
        val staleMs = TimeUnit.DAYS.toMillis(STALE_AFTER_DAYS)
        return if (ageMs >= staleMs) {
            BackupFreshnessStatus.STALE
        } else {
            BackupFreshnessStatus.FRESH
        }
    }

    fun shouldRemind(
        hasUserData: Boolean,
        lastBackupAtEpochMillis: Long?,
        mutedUntilEpochMillis: Long? = null,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val mutedUntil = mutedUntilEpochMillis?.takeIf { it > 0L }
        val muteActive = (mutedUntil != null) && (mutedUntil > nowEpochMillis)
        return hasUserData &&
            !muteActive &&
            (status(lastBackupAtEpochMillis, nowEpochMillis) != BackupFreshnessStatus.FRESH)
    }

    fun muteUntil(
        days: Long,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): Long = nowEpochMillis + TimeUnit.DAYS.toMillis(days.coerceAtLeast(1L))
}
