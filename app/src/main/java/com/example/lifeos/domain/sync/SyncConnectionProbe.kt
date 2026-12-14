package com.example.lifeos.domain.sync

/**
 * Seçili eşitleme hedefinin erişilebilirliğini kontrol eder (S8).
 * SAF izin kaybı veya WebDAV kopukluğu [SyncConnectionProbeResult.Broken] döner.
 */
interface SyncConnectionProbe {
    suspend fun probe(): SyncConnectionProbeResult
}
