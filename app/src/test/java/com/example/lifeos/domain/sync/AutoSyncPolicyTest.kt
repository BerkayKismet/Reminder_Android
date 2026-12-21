package com.example.lifeos.domain.sync

import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.UserPreferences
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoSyncPolicyTest {

    private fun millis(hour: Int) = LocalDate.of(2026, 12, 14)
        .atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun disabledWhenIntervalOff() {
        val decision = AutoSyncPolicy.shouldRun(
            preferences = UserPreferences(
                syncOptInEnabled = true,
                syncFolderUri = "content://tree/1",
                autoSyncInterval = AutoSyncInterval.OFF,
                quietHoursEnabled = false,
            ),
            nowMillis = millis(12),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.DISABLED, decision)
    }

    @Test
    fun gateClosedWithoutFolder() {
        val decision = AutoSyncPolicy.shouldRun(
            preferences = UserPreferences(
                syncOptInEnabled = true,
                syncFolderUri = null,
                autoSyncInterval = AutoSyncInterval.EVERY_6_HOURS,
                quietHoursEnabled = false,
            ),
            nowMillis = millis(12),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.GATE_CLOSED, decision)
    }

    @Test
    fun quietHoursBlocksRun() {
        val decision = AutoSyncPolicy.shouldRun(
            preferences = UserPreferences(
                syncOptInEnabled = true,
                syncFolderUri = "content://tree/1",
                autoSyncInterval = AutoSyncInterval.EVERY_6_HOURS,
                quietHoursEnabled = true,
            ),
            nowMillis = millis(23),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.QUIET_HOURS, decision)
    }

    @Test
    fun runWhenReadyOutsideQuietHours() {
        val decision = AutoSyncPolicy.shouldRun(
            preferences = UserPreferences(
                syncOptInEnabled = true,
                syncFolderUri = "content://tree/1",
                autoSyncInterval = AutoSyncInterval.EVERY_12_HOURS,
                quietHoursEnabled = true,
            ),
            nowMillis = millis(10),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.RUN, decision)
    }
}
