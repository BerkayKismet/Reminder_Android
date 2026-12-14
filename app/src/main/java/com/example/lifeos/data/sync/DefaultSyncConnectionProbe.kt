package com.example.lifeos.data.sync

import com.example.lifeos.domain.model.SyncCarrier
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
    private val webDav: WebDavSyncTransport,
) : SyncConnectionProbe {
    override suspend fun probe(): SyncConnectionProbeResult {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!prefs.syncOptInEnabled) {
            return SyncConnectionProbeResult.NotConfigured
        }
        if (!SyncGate.isEnabled(
                prefs.syncOptInEnabled,
                prefs.syncFolderUri,
                prefs.syncCarrier,
                prefs.webDavUrl,
            )
        ) {
            return SyncConnectionProbeResult.NotConfigured
        }
        return when (prefs.syncCarrier) {
            SyncCarrier.SAF -> {
                if (storage.hasUsableFolderAccess(prefs.syncFolderUri)) {
                    SyncConnectionProbeResult.Ok
                } else {
                    SyncConnectionProbeResult.Broken(SyncConnectionIssue.SAF_PERMISSION_LOST)
                }
            }
            SyncCarrier.WEBDAV -> webDav.probeAccess()
        }
    }
}
