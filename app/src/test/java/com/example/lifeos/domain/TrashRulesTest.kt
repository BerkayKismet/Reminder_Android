package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrashRulesTest {

    @Test
    fun expireBefore_isRetentionDaysEarlier() {
        val now = 1_000_000_000_000L
        assertEquals(
            now - TrashRules.RETENTION_DAYS * 24L * 60L * 60L * 1000L,
            TrashRules.expireBeforeEpochMillis(now),
        )
    }

    @Test
    fun isExpired_onlyAfterRetention() {
        val deletedAt = 1_000L
        val expiresAt = deletedAt + TrashRules.retentionMillis()
        assertFalse(TrashRules.isExpired(deletedAt, expiresAt - 1L))
        assertTrue(TrashRules.isExpired(deletedAt, expiresAt))
    }

    @Test
    fun daysRemaining_roundsUp() {
        val deletedAt = 0L
        val oneDay = 24L * 60L * 60L * 1000L
        assertEquals(TrashRules.RETENTION_DAYS, TrashRules.daysRemaining(deletedAt, 0L))
        assertEquals(1, TrashRules.daysRemaining(deletedAt, oneDay * (TrashRules.RETENTION_DAYS - 1)))
        assertEquals(0, TrashRules.daysRemaining(deletedAt, oneDay * TrashRules.RETENTION_DAYS))
    }
}
