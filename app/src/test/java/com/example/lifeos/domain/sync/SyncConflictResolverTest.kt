package com.example.lifeos.domain.sync

import org.junit.Assert.assertEquals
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
}
