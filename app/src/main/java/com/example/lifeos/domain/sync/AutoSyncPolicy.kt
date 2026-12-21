package com.example.lifeos.domain.sync

import com.example.lifeos.domain.QuietHoursCalculator
import com.example.lifeos.domain.model.UserPreferences

/**
 * Otomatik G1 sync çalıştırma kararı (opt-in + taşıyıcı + quiet hours).
 */
object AutoSyncPolicy {

    fun shouldRun(
        preferences: UserPreferences,
        hasPassphrase: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ): AutoSyncDecision {
        if (!preferences.autoSyncInterval.isEnabled) return AutoSyncDecision.DISABLED
        if (!SyncGate.isEnabled(
                preferences.syncOptInEnabled,
                preferences.syncFolderUri,
                preferences.syncCarrier,
                preferences.webDavUrl,
            )
        ) {
            return AutoSyncDecision.GATE_CLOSED
        }
        if (!hasPassphrase) return AutoSyncDecision.MISSING_PASSPHRASE
        if (QuietHoursCalculator.deferIfNeeded(nowMillis, preferences) > nowMillis) {
            return AutoSyncDecision.QUIET_HOURS
        }
        return AutoSyncDecision.RUN
    }
}

enum class AutoSyncDecision {
    RUN,
    DISABLED,
    GATE_CLOSED,
    MISSING_PASSPHRASE,
    QUIET_HOURS,
}
