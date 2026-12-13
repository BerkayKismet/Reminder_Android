package com.example.lifeos.domain.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCalendarUidsTest {
    @Test
    fun forTask_roundTrips() {
        val uid = DeviceCalendarUids.forTask(42L)
        assertEquals("task-42@yasam-isletim-sistemi", uid)
        assertEquals(42L, DeviceCalendarUids.taskIdOrNull(uid))
        assertTrue(DeviceCalendarUids.isAppOwned(uid))
    }

    @Test
    fun foreignUid_isNotOwned() {
        assertNull(DeviceCalendarUids.taskIdOrNull("meeting-1@other"))
        assertFalse(DeviceCalendarUids.isAppOwned("meeting-1@other"))
        assertFalse(DeviceCalendarUids.isAppOwned(null))
    }
}
