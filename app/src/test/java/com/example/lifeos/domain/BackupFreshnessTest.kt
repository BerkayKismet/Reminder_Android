package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class BackupFreshnessTest {
    @Test
    fun status_never_whenNullOrNonPositive() {
        assertEquals(BackupFreshnessStatus.NEVER, BackupFreshness.status(null))
        assertEquals(BackupFreshnessStatus.NEVER, BackupFreshness.status(0L))
        assertEquals(BackupFreshnessStatus.NEVER, BackupFreshness.status(-1L))
    }

    @Test
    fun status_fresh_withinWindow() {
        val now = 1_700_000_000_000L
        val thirteenDaysAgo = now - TimeUnit.DAYS.toMillis(13)
        assertEquals(
            BackupFreshnessStatus.FRESH,
            BackupFreshness.status(thirteenDaysAgo, now),
        )
    }

    @Test
    fun status_stale_afterWindow() {
        val now = 1_700_000_000_000L
        val fourteenDaysAgo = now - TimeUnit.DAYS.toMillis(BackupFreshness.STALE_AFTER_DAYS)
        assertEquals(
            BackupFreshnessStatus.STALE,
            BackupFreshness.status(fourteenDaysAgo, now),
        )
    }

    @Test
    fun shouldRemind_requiresUserDataAndNonFresh() {
        val now = 1_700_000_000_000L
        assertFalse(BackupFreshness.shouldRemind(hasUserData = false, lastBackupAtEpochMillis = null))
        assertTrue(
            BackupFreshness.shouldRemind(
                hasUserData = true,
                lastBackupAtEpochMillis = null,
                nowEpochMillis = now,
            ),
        )
        assertFalse(
            BackupFreshness.shouldRemind(
                hasUserData = true,
                lastBackupAtEpochMillis = now - TimeUnit.DAYS.toMillis(1),
                nowEpochMillis = now,
            ),
        )
    }

    @Test
    fun shouldRemind_respectsMuteWindow() {
        val now = 1_700_000_000_000L
        val mutedUntil = BackupFreshness.muteUntil(BackupFreshness.MUTE_DAYS, now)
        assertFalse(
            BackupFreshness.shouldRemind(
                hasUserData = true,
                lastBackupAtEpochMillis = null,
                mutedUntilEpochMillis = mutedUntil,
                nowEpochMillis = now,
            ),
        )
        assertTrue(
            BackupFreshness.shouldRemind(
                hasUserData = true,
                lastBackupAtEpochMillis = null,
                mutedUntilEpochMillis = now - 1L,
                nowEpochMillis = now,
            ),
        )
    }

    @Test
    fun muteUntil_addsDays() {
        val now = 1_000L
        val expected = now + TimeUnit.DAYS.toMillis(BackupFreshness.POSTPONE_DAYS)
        val actual = BackupFreshness.muteUntil(BackupFreshness.POSTPONE_DAYS, now)
        assertEquals(expected, actual)
    }
}
