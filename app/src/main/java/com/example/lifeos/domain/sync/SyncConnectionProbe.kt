package com.example.lifeos.domain.sync

/**
 * Seçili eşitleme hedefinin erişilebilirliğini kontrol eder (S8).
 * SAF izin kaybı [SyncConnectionProbeResult.Broken] döner.
 */
interface SyncConnectionProbe {
    suspend fun probe(): SyncConnectionProbeResult
}
