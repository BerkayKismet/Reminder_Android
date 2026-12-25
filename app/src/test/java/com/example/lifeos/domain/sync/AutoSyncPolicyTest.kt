package com.example.lifeos.domain.sync

import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoSyncPolicyTest {

    @Test
    fun disabledWhenIntervalOff() {
        val decision = AutoSyncPolicy.shouldRun(
            preferences = UserPreferences(
                syncOptInEnabled = true,
                syncFolderUri = "content://tree/1",
                autoSyncInterval = AutoSyncInterval.OFF,
            ),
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
            ),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.GATE_CLOSED, decision)
    }

    @Test
    fun runWhenReady() {
        val decision = AutoSyncPolicy.shouldRun(
            preferences = UserPreferences(
                syncOptInEnabled = true,
                syncFolderUri = "content://tree/1",
                autoSyncInterval = AutoSyncInterval.EVERY_12_HOURS,
            ),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.RUN, decision)
    }
}
