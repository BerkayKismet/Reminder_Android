package com.example.lifeos.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupEnvelopeTest {
    @Test
    fun largeCiphertextIsReadBackIntact() {
        val payload = BackupCrypto.EncryptedPayload(
            saltBase64 = "tuz",
            ivBase64 = "iv",
            ciphertextBase64 = "Ab/+".repeat(500_000),
            iterations = 10,
            kdf = "a\"b\\c",
        )

        val document = BackupEnvelope.wrap(payload)

        assertTrue(BackupEnvelope.isEncryptedDocument(document))
        assertEquals(payload, BackupEnvelope.unwrapToPayload(document))
    }
}
