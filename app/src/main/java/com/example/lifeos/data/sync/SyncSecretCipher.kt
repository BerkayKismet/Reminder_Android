package com.example.lifeos.data.sync

import com.google.crypto.tink.Aead
import java.util.Base64

/**
 * Tink [Aead] ile sync secret şifreleme. Associated data olarak preference anahtarı kullanılır.
 */
internal class SyncSecretCipher(
    private val aead: Aead,
) {
    fun encrypt(plain: CharArray, associatedDataKey: String): String {
        val plainBytes = String(plain).toByteArray(Charsets.UTF_8)
        val cipherBytes = aead.encrypt(plainBytes, associatedDataKey.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(cipherBytes)
    }

    fun decrypt(cipherBase64: String, associatedDataKey: String): CharArray? {
        return runCatching {
            val cipherBytes = Base64.getDecoder().decode(cipherBase64)
            val plainBytes = aead.decrypt(
                cipherBytes,
                associatedDataKey.toByteArray(Charsets.UTF_8),
            )
            String(plainBytes, Charsets.UTF_8).toCharArray()
        }.getOrNull()
    }
}
