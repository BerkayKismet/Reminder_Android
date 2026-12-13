package com.example.lifeos.domain.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupFieldParsersTest {

    @Test
    fun resolveIsStarred_usesExplicitStarredFlag() {
        assertTrue(
            BackupFieldParsers.resolveIsStarred(isStarred = true, priority = "NONE"),
        )
        assertFalse(
            BackupFieldParsers.resolveIsStarred(isStarred = false, priority = "HIGH"),
        )
    }

    @Test
    fun resolveIsStarred_mapsLegacyPriorityWhenStarredMissing() {
        assertTrue(BackupFieldParsers.resolveIsStarred(priority = "HIGH"))
        assertTrue(BackupFieldParsers.resolveIsStarred(priority = "medium"))
        assertTrue(BackupFieldParsers.resolveIsStarred(priority = "LOW"))
        assertFalse(BackupFieldParsers.resolveIsStarred(priority = "NONE"))
        assertFalse(BackupFieldParsers.resolveIsStarred(priority = null))
    }

    @Test
    fun resolveIsStarred_treatsPinnedAsStarred() {
        assertTrue(
            BackupFieldParsers.resolveIsStarred(isStarred = false, isPinned = true),
        )
        assertTrue(
            BackupFieldParsers.resolveIsStarred(priority = "NONE", isPinned = true),
        )
    }
}
