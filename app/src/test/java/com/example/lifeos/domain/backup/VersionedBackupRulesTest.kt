package com.example.lifeos.domain.backup

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionedBackupRulesTest {

    private val sampleEpoch: Long =
        Instant.parse("2026-03-14T13:30:00Z").toEpochMilli()

    @Test
    fun fileNameFor_usesUtcStampAndSuffix() {
        val name = VersionedBackupRules.fileNameFor(sampleEpoch)
        assertEquals("yasam-backup-20260314-133000.enc.json", name)
        assertTrue(VersionedBackupRules.isVersionedBackupFileName(name))
    }

    @Test
    fun parseEpochMillisFromFileName_roundTrips() {
        val name = VersionedBackupRules.fileNameFor(sampleEpoch)
        assertEquals(sampleEpoch, VersionedBackupRules.parseEpochMillisFromFileName(name))
    }

    @Test
    fun isVersionedBackupFileName_rejectsSyncAndPlainNames() {
        assertFalse(
            VersionedBackupRules.isVersionedBackupFileName(BackupFormats.SYNC_FILE_NAME),
        )
        assertFalse(
            VersionedBackupRules.isVersionedBackupFileName(BackupFormats.ENCRYPTED_FILE_NAME),
        )
        assertFalse(
            VersionedBackupRules.isVersionedBackupFileName("yasam-backup-20260314.enc.json"),
        )
        assertNull(VersionedBackupRules.parseEpochMillisFromFileName("random.json"))
    }

    @Test
    fun sortNewestFirst_ordersByCreatedAt() {
        val older = VersionedBackupCopy("a", "uri-a", 100L)
        val newer = VersionedBackupCopy("b", "uri-b", 200L)
        assertEquals(
            listOf(newer, older),
            VersionedBackupRules.sortNewestFirst(listOf(older, newer)),
        )
    }

    @Test
    fun verifyEncryptedCopy_acceptsRoundTripPayload() {
        val plain = """{"version":${BackupFormats.VERSION},"exportedAt":1,"tasks":[]}"""
        val passphrase = "guclu-parola".toCharArray()
        val encrypted = BackupEnvelope.encryptDocument(plain, passphrase.copyOf())
        assertTrue(VersionedBackupRules.verifyEncryptedCopy(encrypted, passphrase))
    }

    @Test
    fun verifyEncryptedCopy_rejectsWrongPassphraseAndPlainJson() {
        val plain = """{"version":${BackupFormats.VERSION},"tasks":[]}"""
        val encrypted = BackupEnvelope.encryptDocument(plain, "dogru-parola".toCharArray())
        assertFalse(
            VersionedBackupRules.verifyEncryptedCopy(encrypted, "yanlis-parola".toCharArray()),
        )
        assertFalse(
            VersionedBackupRules.verifyEncryptedCopy(plain, "dogru-parola".toCharArray()),
        )
    }

    @Test
    fun commitIfVerified_deletesOnlyNewCopyOnFailedVerify() {
        val existing = mutableSetOf("uri-old")
        var deleted: String? = null
        val result = VersionedBackupRules.commitIfVerified(
            createAndWrite = { "uri-new" },
            readBack = { "not-encrypted" },
            verify = { false },
            deleteNew = { deleted = it },
            existingUriStrings = existing,
            uriOf = { it },
        )
        assertTrue(result.isFailure)
        assertEquals("uri-new", deleted)
        assertEquals(setOf("uri-old"), existing)
    }

    @Test
    fun commitIfVerified_keepsNewCopyWhenVerified() {
        val existing = mutableSetOf("uri-old")
        var deleted: String? = null
        val result = VersionedBackupRules.commitIfVerified(
            createAndWrite = { "uri-new" },
            readBack = { "ok" },
            verify = { it == "ok" },
            deleteNew = { deleted = it },
            existingUriStrings = existing,
            uriOf = { it },
        )
        assertEquals("uri-new", result.getOrNull())
        assertNull(deleted)
        assertEquals(setOf("uri-old"), existing)
    }

    @Test
    fun commitIfVerified_deletesNewCopyWhenReadThrows() {
        val existing = mutableSetOf("uri-old")
        var deleted: String? = null
        val result = VersionedBackupRules.commitIfVerified(
            createAndWrite = { "uri-new" },
            readBack = { error("read failed") },
            verify = { true },
            deleteNew = { deleted = it },
            existingUriStrings = existing,
            uriOf = { it },
        )
        assertTrue(result.isFailure)
        assertEquals("uri-new", deleted)
        assertEquals(setOf("uri-old"), existing)
    }
}
