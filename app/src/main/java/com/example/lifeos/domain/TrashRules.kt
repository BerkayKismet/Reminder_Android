package com.example.lifeos.domain

/**
 * Çöp kutusu saklama kuralları (S1).
 * Soft-delete sonrası [RETENTION_DAYS] gün içinde geri getirilebilir.
 */
object TrashRules {
    const val RETENTION_DAYS = 30

    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L

    fun retentionMillis(): Long = RETENTION_DAYS * MILLIS_PER_DAY

    /** Bu eşikten eski `deletedAt` değerleri kalıcı silinmeye adaydır. */
    fun expireBeforeEpochMillis(nowEpochMillis: Long): Long =
        nowEpochMillis - retentionMillis()

    fun isExpired(deletedAtEpochMillis: Long, nowEpochMillis: Long): Boolean =
        deletedAtEpochMillis <= expireBeforeEpochMillis(nowEpochMillis)

    fun daysRemaining(deletedAtEpochMillis: Long, nowEpochMillis: Long): Int {
        val remaining = deletedAtEpochMillis + retentionMillis() - nowEpochMillis
        if (remaining <= 0L) return 0
        return ((remaining + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY).toInt()
    }
}
