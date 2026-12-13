package com.example.lifeos.data.sync

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.BeforeClass
import org.junit.Test

class SyncSecretCipherTest {

    companion object {
        @JvmStatic
        @BeforeClass
        fun registerTink() {
            AeadConfig.register()
        }
    }

    @Suppress("DEPRECATION")
    private fun newCipher(): SyncSecretCipher {
        val handle = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM)
        val aead = handle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        return SyncSecretCipher(aead)
    }

    @Test
    fun roundTrip_preservesSecret() {
        val cipher = newCipher()
        val secret = "s3cret-pass".toCharArray()
        val encoded = cipher.encrypt(secret, "auto_sync_passphrase")
        val decoded = cipher.decrypt(encoded, "auto_sync_passphrase")
        assertArrayEquals(secret, decoded)
    }

    @Test
    fun decrypt_wrongAssociatedData_returnsNull() {
        val cipher = newCipher()
        val encoded = cipher.encrypt("pwd".toCharArray(), "auto_sync_passphrase")
        assertNull(cipher.decrypt(encoded, "webdav_password"))
    }
}
