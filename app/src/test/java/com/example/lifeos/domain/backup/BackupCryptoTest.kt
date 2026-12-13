package com.example.lifeos.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {

    @Test
    fun roundTripEncryptDecrypt() {
        val plain = """{"version":8,"tasks":[]}"""
        val passphrase = "gizli-parola".toCharArray()
        val encrypted = BackupEnvelope.encryptDocument(plain, passphrase)
        assertTrue(BackupEnvelope.isEncryptedDocument(encrypted))
        assertFalse(BackupEnvelope.isEncryptedDocument(plain))
        val restored = BackupEnvelope.decryptDocument(encrypted, passphrase.copyOf())
        assertEquals(plain, restored)
    }

    @Test
    fun wrongPassphraseFailsWithoutLeaking() {
        val plain = "{\"version\":8}"
        val encrypted = BackupEnvelope.encryptDocument(plain, "dogru-parola".toCharArray())
        assertThrows(BackupWrongPassphraseException::class.java) {
            BackupEnvelope.decryptDocument(encrypted, "yanlis-parola".toCharArray())
        }
    }

    @Test
    fun plaintextJsonIsNotTreatedAsEncrypted() {
        val plain = """{"version":8,"exportedAt":1,"categories":[],"tasks":[]}"""
        assertFalse(BackupEnvelope.isEncryptedDocument(plain))
    }
}
