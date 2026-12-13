package com.example.lifeos.domain.sync

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncConflictResolverTest {

    @Test
    fun lastWriteWinsPrefersNewerRemote() {
        val chosen = SyncConflictResolver.choose(
            local = "local",
            remote = "remote",
            localUpdatedAtEpochMs = 10L,
            remoteUpdatedAtEpochMs = 20L,
        )
        assertEquals("remote", chosen)
    }

    @Test
    fun equalTimestampsPreferDevice() {
        val chosen = SyncConflictResolver.choose(
            local = "local",
            remote = "remote",
            localUpdatedAtEpochMs = 5L,
            remoteUpdatedAtEpochMs = 5L,
        )
        assertEquals("local", chosen)
    }

    @Test
    fun noOpTransportNeverPushes() = runBlocking {
        val transport = NoOpSyncTransport()
        assertFalse(transport.isReady())
        val push = transport.push(
            SyncSnapshot(
                payloadUtf8 = "{}",
                contentVersion = 9,
                createdAtEpochMs = 1L,
            ),
        )
        assertEquals(SyncResult.Skipped, push)
        assertEquals(SyncPullResult.Skipped, transport.pull())
        assertTrue(transport.id == SyncTransportId.NO_OP)
    }
}
