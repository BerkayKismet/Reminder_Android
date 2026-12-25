package com.example.lifeos.domain.backup

/**
 * Şifreli yedek zarfı (düz JSON metin) ↔ içerik. org.json kullanmaz (domain + JVM unit test).
 */
object BackupEnvelope {
    fun isEncryptedDocument(raw: String): Boolean {
        val trimmed = raw.trimStart()
        if (!trimmed.startsWith("{")) return false
        return readStringField(trimmed, BackupFormats.JSON_KEY_FORMAT) ==
            BackupFormats.ENCRYPTED_FORMAT
    }

    fun wrap(payload: BackupCrypto.EncryptedPayload): String {
        return buildString {
            appendLine("{")
            appendLine("  \"${BackupFormats.JSON_KEY_FORMAT}\": \"${BackupFormats.ENCRYPTED_FORMAT}\",")
            appendLine(
                "  \"${BackupFormats.JSON_KEY_FORMAT_VERSION}\": " +
                    "${BackupFormats.ENCRYPTED_FORMAT_VERSION},",
            )
            appendLine("  \"${BackupFormats.JSON_KEY_KDF}\": \"${escape(payload.kdf)}\",")
            appendLine("  \"${BackupFormats.JSON_KEY_ITERATIONS}\": ${payload.iterations},")
            appendLine("  \"${BackupFormats.JSON_KEY_SALT}\": \"${escape(payload.saltBase64)}\",")
            appendLine("  \"${BackupFormats.JSON_KEY_IV}\": \"${escape(payload.ivBase64)}\",")
            appendLine(
                "  \"${BackupFormats.JSON_KEY_CIPHERTEXT}\": \"${escape(payload.ciphertextBase64)}\"",
            )
            append("}")
        }
    }

    fun unwrapToPayload(raw: String): BackupCrypto.EncryptedPayload {
        require(isEncryptedDocument(raw)) { "Not an encrypted backup" }
        val formatVersion = readIntField(raw, BackupFormats.JSON_KEY_FORMAT_VERSION)
            ?: error("Missing formatVersion")
        require(formatVersion in 1..BackupFormats.ENCRYPTED_FORMAT_VERSION) {
            "Unsupported encrypted format version: $formatVersion"
        }
        return BackupCrypto.EncryptedPayload(
            saltBase64 = readStringField(raw, BackupFormats.JSON_KEY_SALT)
                ?: error("Missing salt"),
            ivBase64 = readStringField(raw, BackupFormats.JSON_KEY_IV)
                ?: error("Missing iv"),
            ciphertextBase64 = readStringField(raw, BackupFormats.JSON_KEY_CIPHERTEXT)
                ?: error("Missing ciphertext"),
            iterations = readIntField(raw, BackupFormats.JSON_KEY_ITERATIONS)
                ?: error("Missing iterations"),
            kdf = readStringField(raw, BackupFormats.JSON_KEY_KDF)
                ?: error("Missing kdf"),
        )
    }

    fun encryptDocument(plaintextJson: String, passphrase: CharArray): String {
        val payload = BackupCrypto.encrypt(plaintextJson, passphrase)
        return wrap(payload)
    }

    fun decryptDocument(raw: String, passphrase: CharArray): String {
        val payload = unwrapToPayload(raw)
        return BackupCrypto.decrypt(payload, passphrase)
    }

    private fun escape(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")

    private fun readStringField(json: String, key: String): String? {
        val opening = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"").find(json) ?: return null
        // Değer regex ile eşlenmez: büyük şifreli metinde geri izleme yığını taşar.
        val start = opening.range.last + 1
        var end = start
        while (end < json.length && json[end] != '"') {
            end += if (json[end] == '\\') 2 else 1
        }
        if (end >= json.length) return null
        return json.substring(start, end)
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
    }

    private fun readIntField(json: String, key: String): Int? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+)")
        val match = pattern.find(json) ?: return null
        return match.groupValues[1].toIntOrNull()
    }
}
