package com.example.lifeos.domain.backup

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Sürümlü (tarihli) şifreli yedek dosya adları ve doğrulama (S6).
 *
 * Yeni kopya yazıldıktan sonra okunup doğrulanamazsa yalnızca o kopya silinir;
 * önceki sağlam kopyalara dokunulmaz.
 */
object VersionedBackupRules {
    const val FILE_PREFIX = "yasam-backup-"
    const val FILE_SUFFIX = ".enc.json"

    private val stampFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC)

    private val fileNameRegex =
        Regex("^${Regex.escape(FILE_PREFIX)}(\\d{8}-\\d{6})${Regex.escape(FILE_SUFFIX)}$")

    fun fileNameFor(epochMillis: Long): String {
        val stamp = stampFormatter.format(Instant.ofEpochMilli(epochMillis))
        return "$FILE_PREFIX$stamp$FILE_SUFFIX"
    }

    fun isVersionedBackupFileName(fileName: String): Boolean =
        fileNameRegex.matches(fileName)

    fun parseEpochMillisFromFileName(fileName: String): Long? {
        val match = fileNameRegex.matchEntire(fileName) ?: return null
        val stamp = match.groupValues[1]
        return runCatching {
            Instant.from(stampFormatter.parse(stamp)).toEpochMilli()
        }.getOrNull()
    }

    fun sortNewestFirst(copies: List<VersionedBackupCopy>): List<VersionedBackupCopy> =
        copies.sortedByDescending { it.createdAtEpochMillis }

    /**
     * Yazılan şifreli gövdeyi parola ile çözüp biçim sürümünü doğrular.
     * Başarısızsa false; çağıran yalnızca yeni kopyayı siler.
     */
    fun verifyEncryptedCopy(raw: String, passphrase: CharArray): Boolean {
        if (!BackupEnvelope.isEncryptedDocument(raw)) return false
        return try {
            val plain = BackupEnvelope.decryptDocument(raw, passphrase)
            val version = readBackupVersion(plain) ?: return false
            version in 1..BackupFormats.VERSION
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Yeni kopyayı oluşturup doğrular. Doğrulama başarısızsa [deleteNew] çağrılır;
     * [existingUriStrings] listesine asla dokunulmaz.
     */
    fun <T> commitIfVerified(
        createAndWrite: () -> T,
        readBack: (T) -> String,
        verify: (String) -> Boolean,
        deleteNew: (T) -> Unit,
        existingUriStrings: Collection<String> = emptyList(),
        uriOf: (T) -> String,
    ): Result<T> {
        val created = runCatching(createAndWrite).getOrElse { return Result.failure(it) }
        val createdUri = uriOf(created)
        require(createdUri !in existingUriStrings) {
            "Yeni kopya mevcut URI ile çakışmamalı"
        }
        return try {
            val raw = readBack(created)
            if (!verify(raw)) {
                deleteNew(created)
                Result.failure(IllegalStateException("Yeni yedek kopyası doğrulanamadı"))
            } else {
                Result.success(created)
            }
        } catch (error: Exception) {
            val _ = runCatching { deleteNew(created) }
            Result.failure(error)
        }
    }

    private fun readBackupVersion(plainJson: String): Int? {
        val pattern = Regex("\"version\"\\s*:\\s*(-?\\d+)")
        val match = pattern.find(plainJson) ?: return null
        return match.groupValues[1].toIntOrNull()
    }
}
