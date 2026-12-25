package com.example.lifeos.domain.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncGateTest {

    @Test
    fun disabledWhenOptInOffEvenWithFolder() {
        assertFalse(SyncGate.isEnabled(optIn = false, folderUri = "content://tree/abc"))
    }

    @Test
    fun disabledWhenFolderMissing() {
        assertFalse(SyncGate.isEnabled(optIn = true, folderUri = null))
        assertFalse(SyncGate.isEnabled(optIn = true, folderUri = ""))
        assertFalse(SyncGate.isEnabled(optIn = true, folderUri = "   "))
    }

    @Test
    fun enabledOnlyWithOptInAndFolder() {
        assertTrue(SyncGate.isEnabled(optIn = true, folderUri = "content://tree/abc"))
    }

}
