package com.example.lifeos.domain

import com.example.lifeos.domain.model.Asset
import java.time.LocalDate

/**
 * "Sonraki bakım" panosu: yaklaşan veya gecikmiş bakım tarihli varlıklar.
 */
object MaintenanceDueCalculator {
    const val LOOKAHEAD_DAYS: Long = 14

    fun isDue(
        asset: Asset,
        today: LocalDate = LocalDate.now(),
        lookaheadDays: Long = LOOKAHEAD_DAYS,
    ): Boolean {
        if (asset.isArchived) return false
        if (asset.maintenance.isKmReached) return true
        val next = asset.nextMaintenanceAt ?: return false
        val horizon = today.plusDays(lookaheadDays)
        return !next.isAfter(horizon)
    }

    fun filterDue(
        assets: List<Asset>,
        today: LocalDate = LocalDate.now(),
        lookaheadDays: Long = LOOKAHEAD_DAYS,
    ): List<Asset> = assets
        .filter { isDue(it, today, lookaheadDays) }
        .sortedWith(
            compareBy<Asset> { it.nextMaintenanceAt }
                .thenBy { it.displayName.lowercase() },
        )
}
