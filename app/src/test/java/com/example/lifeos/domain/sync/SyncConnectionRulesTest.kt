package com.example.lifeos.domain.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncConnectionRulesTest {
    @Test
    fun brokenShowsSuccessAndErrorSeparately() {
        val view = SyncConnectionRules.view(
            probe = SyncConnectionProbeResult.Broken(SyncConnectionIssue.SAF_PERMISSION_LOST),
            lastSuccessAtEpochMillis = 1_000L,
            lastErrorAtEpochMillis = 2_000L,
        )

        assertTrue(view.isBroken)
        assertTrue(view.showSeparateTimestamps)
        assertEquals(1_000L, view.lastSuccessAtEpochMillis)
        assertEquals(2_000L, view.lastErrorAtEpochMillis)
        assertEquals(SyncConnectionIssue.SAF_PERMISSION_LOST, view.issue)
    }

    @Test
    fun okClearsErrorTimestampAfterRepairProbe() {
        val stamps = SyncConnectionRules.timestampsAfterProbe(
            lastSuccessAtEpochMillis = 1_000L,
            lastErrorAtEpochMillis = 2_000L,
            probe = SyncConnectionProbeResult.Ok,
            nowEpochMillis = 3_000L,
        )

        assertEquals(1_000L, stamps.lastSuccessAtEpochMillis)
        assertNull(stamps.lastErrorAtEpochMillis)
    }

    @Test
    fun brokenProbeRecordsErrorWithoutErasingSuccess() {
        val stamps = SyncConnectionRules.timestampsAfterProbe(
            lastSuccessAtEpochMillis = 1_000L,
            lastErrorAtEpochMillis = null,
            probe = SyncConnectionProbeResult.Broken(
                SyncConnectionIssue.WEBDAV_UNREACHABLE,
            ),
            nowEpochMillis = 5_000L,
        )

        assertEquals(1_000L, stamps.lastSuccessAtEpochMillis)
        assertEquals(5_000L, stamps.lastErrorAtEpochMillis)
    }

    @Test
    fun syncFailureKeepsLastSuccess() {
        val stamps = SyncConnectionRules.timestampsAfterSyncFailure(
            lastSuccessAtEpochMillis = 9_000L,
            nowEpochMillis = 10_000L,
        )

        assertEquals(9_000L, stamps.lastSuccessAtEpochMillis)
        assertEquals(10_000L, stamps.lastErrorAtEpochMillis)
    }

    @Test
    fun syncSuccessClearsError() {
        val stamps = SyncConnectionRules.timestampsAfterSyncSuccess(nowEpochMillis = 11_000L)

        assertEquals(11_000L, stamps.lastSuccessAtEpochMillis)
        assertNull(stamps.lastErrorAtEpochMillis)
    }

    @Test
    fun reachableConnectionDoesNotForceSeparateTimestamps() {
        val view = SyncConnectionRules.view(
            probe = SyncConnectionProbeResult.Ok,
            lastSuccessAtEpochMillis = 1_000L,
            lastErrorAtEpochMillis = null,
        )

        assertFalse(view.isBroken)
        assertFalse(view.showSeparateTimestamps)
        assertEquals(SyncConnectionIssue.NONE, view.issue)
    }
}
