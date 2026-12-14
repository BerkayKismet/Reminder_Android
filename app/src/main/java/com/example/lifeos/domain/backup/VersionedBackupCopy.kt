package com.example.lifeos.domain.backup

/**
 * Seçili klasördeki tarihli şifreli yedek kopyası (S6).
 * [uriString] SAF belge URI’sidir; domain Android API’ye bağlanmaz.
 */
data class VersionedBackupCopy(
    val fileName: String,
    val uriString: String,
    val createdAtEpochMillis: Long,
)
