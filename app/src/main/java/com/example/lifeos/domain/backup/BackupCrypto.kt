package com.example.lifeos.domain.backup

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Passphrase → PBKDF2-HmacSHA256 + AES-GCM (domain; Android API yok).
 */
object BackupCrypto {
    const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
    const val KEY_BITS = 256
    const val GCM_TAG_BITS = 128
    const val DEFAULT_ITERATIONS = 210_000
    const val SALT_BYTES = 16
    const val IV_BYTES = 12

    data class EncryptedPayload(
        val saltBase64: String,
        val ivBase64: String,
        val ciphertextBase64: String,
        val iterations: Int = DEFAULT_ITERATIONS,
        val kdf: String = KDF_ALGORITHM,
    )

    fun encrypt(plaintextUtf8: String, passphrase: CharArray): EncryptedPayload {
        require(passphrase.size >= BackupFormats.MIN_PASSPHRASE_LENGTH) {
            "Passphrase too short"
        }
        val salt = randomBytes(SALT_BYTES)
        val iv = randomBytes(IV_BYTES)
        val key = deriveKey(passphrase, salt, DEFAULT_ITERATIONS)
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextUtf8.toByteArray(Charsets.UTF_8))
        return EncryptedPayload(
            saltBase64 = encode(salt),
            ivBase64 = encode(iv),
            ciphertextBase64 = encode(ciphertext),
            iterations = DEFAULT_ITERATIONS,
            kdf = KDF_ALGORITHM,
        )
    }

    fun decrypt(payload: EncryptedPayload, passphrase: CharArray): String {
        require(payload.iterations >= 10_000) { "KDF iterations too low" }
        require(payload.kdf == KDF_ALGORITHM) { "Unsupported KDF: ${payload.kdf}" }
        val salt = decode(payload.saltBase64)
        val iv = decode(payload.ivBase64)
        val ciphertext = decode(payload.ciphertextBase64)
        val key = deriveKey(passphrase, salt, payload.iterations)
        return try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            throw BackupWrongPassphraseException()
        }
    }

    private fun deriveKey(
        passphrase: CharArray,
        salt: ByteArray,
        iterations: Int,
    ): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM)
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_BITS)
        val encoded = factory.generateSecret(spec).encoded
        return SecretKeySpec(encoded, "AES")
    }

    private fun randomBytes(size: Int): ByteArray {
        val bytes = ByteArray(size)
        SecureRandom().nextBytes(bytes)
        return bytes
    }

    private fun encode(bytes: ByteArray): String =
        Base64.getEncoder().encodeToString(bytes)

    private fun decode(value: String): ByteArray =
        Base64.getDecoder().decode(value)
}

class BackupPassphraseRequiredException : IllegalArgumentException("Encrypted backup requires passphrase")

class BackupWrongPassphraseException : IllegalArgumentException("Wrong backup passphrase")
