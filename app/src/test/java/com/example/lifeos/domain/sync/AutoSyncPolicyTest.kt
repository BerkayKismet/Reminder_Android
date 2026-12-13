package com.example.lifeos.domain.sync

import com.example.lifeos.domain.model.AutoSyncInterval
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoSyncPolicyTest {

    @Test
    fun disabledWhenIntervalOff() {
        val decision = AutoSyncPolicy.shouldRun(
            syncOptInEnabled = true,
            syncFolderUri = "content://tree/1",
            interval = AutoSyncInterval.OFF,
            quietHoursEnabled = false,
            quietHoursStart = LocalTime.of(22, 0),
            quietHoursEnd = LocalTime.of(7, 0),
            now = LocalTime.of(12, 0),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.DISABLED, decision)
    }

    @Test
    fun gateClosedWithoutFolder() {
        val decision = AutoSyncPolicy.shouldRun(
            syncOptInEnabled = true,
            syncFolderUri = null,
            interval = AutoSyncInterval.EVERY_6_HOURS,
            quietHoursEnabled = false,
            quietHoursStart = LocalTime.of(22, 0),
            quietHoursEnd = LocalTime.of(7, 0),
            now = LocalTime.of(12, 0),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.GATE_CLOSED, decision)
    }

    @Test
    fun quietHoursBlocksRun() {
        val decision = AutoSyncPolicy.shouldRun(
            syncOptInEnabled = true,
            syncFolderUri = "content://tree/1",
            interval = AutoSyncInterval.EVERY_6_HOURS,
            quietHoursEnabled = true,
            quietHoursStart = LocalTime.of(22, 0),
            quietHoursEnd = LocalTime.of(7, 0),
            now = LocalTime.of(23, 0),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.QUIET_HOURS, decision)
    }

    @Test
    fun runWhenReadyOutsideQuietHours() {
        val decision = AutoSyncPolicy.shouldRun(
            syncOptInEnabled = true,
            syncFolderUri = "content://tree/1",
            interval = AutoSyncInterval.EVERY_12_HOURS,
            quietHoursEnabled = true,
            quietHoursStart = LocalTime.of(22, 0),
            quietHoursEnd = LocalTime.of(7, 0),
            now = LocalTime.of(10, 0),
            hasPassphrase = true,
        )
        assertEquals(AutoSyncDecision.RUN, decision)
    }
}
