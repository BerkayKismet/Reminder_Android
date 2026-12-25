package com.example.lifeos.data.sync

import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.SyncConnectionIssue
import com.example.lifeos.domain.sync.SyncConnectionProbe
import com.example.lifeos.domain.sync.SyncConnectionProbeResult
import com.example.lifeos.domain.sync.SyncGate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class DefaultSyncConnectionProbe @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val storage: UserOwnedStorageSyncTransport,
) : SyncConnectionProbe {
    override suspend fun probe(): SyncConnectionProbeResult {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!SyncGate.isEnabled(prefs.syncOptInEnabled, prefs.syncFolderUri)) {
            return SyncConnectionProbeResult.NotConfigured
        }
        return if (storage.hasUsableFolderAccess(prefs.syncFolderUri)) {
            SyncConnectionProbeResult.Ok
        } else {
            SyncConnectionProbeResult.Broken(SyncConnectionIssue.SAF_PERMISSION_LOST)
        }
    }
}
