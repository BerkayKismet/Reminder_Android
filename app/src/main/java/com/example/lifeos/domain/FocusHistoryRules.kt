package com.example.lifeos.domain

import com.example.lifeos.domain.model.FocusSession

/**
 * X2 odak geçmişi: oturum süresini göreve işleme ve tahminle karşılaştırma.
 */
object FocusHistoryRules {
    /** En az bu kadar dakika işlenmişse yarım oturum kaydet/at seçeneği sunulur. */
    const val MIN_SAVEABLE_MINUTES: Int = 1

    fun elapsedMillis(session: FocusSession, nowMillis: Long): Long {
        val remaining = session.remainingMillis(nowMillis)
        return (session.plannedDurationMillis - remaining).coerceAtLeast(0L)
    }

    /** Tamamlanan süreyi aşağı yuvarlar; 59 sn → 0 dk (kaydedilmez). */
    fun elapsedMinutes(session: FocusSession, nowMillis: Long): Int =
        (elapsedMillis(session, nowMillis) / 60_000L).toInt().coerceAtLeast(0)

    fun shouldOfferSave(elapsedMinutes: Int): Boolean =
        elapsedMinutes >= MIN_SAVEABLE_MINUTES

    fun applyLoggedMinutes(currentLogged: Int, sessionMinutes: Int): Int {
        val add = sessionMinutes.coerceAtLeast(0)
        return (currentLogged.coerceAtLeast(0) + add).coerceAtMost(24 * 60 * 30)
    }

    fun comparison(
        loggedMinutes: Int,
        estimatedMinutes: Int?,
    ): FocusEstimateComparison {
        val estimate = estimatedMinutes?.takeIf { it > 0 }
        return FocusEstimateComparison(
            loggedMinutes = loggedMinutes.coerceAtLeast(0),
            estimatedMinutes = estimate,
            deltaMinutes = estimate?.let { loggedMinutes.coerceAtLeast(0) - it },
        )
    }
}

data class FocusEstimateComparison(
    val loggedMinutes: Int,
    val estimatedMinutes: Int?,
    /** Pozitif = tahminden uzun; null = tahmin yok. */
    val deltaMinutes: Int?,
)
