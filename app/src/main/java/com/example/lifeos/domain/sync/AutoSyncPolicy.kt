package com.example.lifeos.domain.sync

import com.example.lifeos.domain.QuietHoursCalculator
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.SyncCarrier
import java.time.LocalTime

/**
 * Otomatik G1 sync çalıştırma kararı (opt-in + taşıyıcı + quiet hours).
 */
object AutoSyncPolicy {

    fun shouldRun(
        syncOptInEnabled: Boolean,
        syncFolderUri: String?,
        interval: AutoSyncInterval,
        quietHoursEnabled: Boolean,
        quietHoursStart: LocalTime,
        quietHoursEnd: LocalTime,
        now: LocalTime = LocalTime.now(),
        hasPassphrase: Boolean,
        syncCarrier: SyncCarrier = SyncCarrier.SAF,
        webDavUrl: String? = null,
    ): AutoSyncDecision {
        if (!interval.isEnabled) return AutoSyncDecision.DISABLED
        if (!SyncGate.isEnabled(syncOptInEnabled, syncFolderUri, syncCarrier, webDavUrl)) {
            return AutoSyncDecision.GATE_CLOSED
        }
        if (!hasPassphrase) return AutoSyncDecision.MISSING_PASSPHRASE
        if (QuietHoursCalculator.isActive(quietHoursEnabled, quietHoursStart, quietHoursEnd) &&
            QuietHoursCalculator.contains(now, quietHoursStart, quietHoursEnd)
        ) {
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
