package com.example.lifeos.data.sync

import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.SyncGate
import com.example.lifeos.domain.sync.SyncPullResult
import com.example.lifeos.domain.sync.SyncResult
import com.example.lifeos.domain.sync.SyncSnapshot
import com.example.lifeos.domain.sync.SyncTransport
import com.example.lifeos.domain.sync.SyncTransportId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Opt-in + seçili taşıyıcı (SAF veya WebDAV) hazır değilse I/O yok.
 */
@Singleton
class GatedSyncTransport @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val userOwnedStorageSyncTransport: UserOwnedStorageSyncTransport,
    private val webDavSyncTransport: WebDavSyncTransport,
) : SyncTransport {
    override val id: SyncTransportId
        get() = SyncTransportId.USER_OWNED_STORAGE

    override suspend fun isReady(): Boolean {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!SyncGate.isEnabled(
                prefs.syncOptInEnabled,
                prefs.syncFolderUri,
                prefs.syncCarrier,
                prefs.webDavUrl,
            )
        ) {
            return false
        }
        return activeTransport(prefs.syncCarrier).isReady()
    }

    override suspend fun push(snapshot: SyncSnapshot): SyncResult {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!SyncGate.isEnabled(
                prefs.syncOptInEnabled,
                prefs.syncFolderUri,
                prefs.syncCarrier,
                prefs.webDavUrl,
            )
        ) {
            return SyncResult.Skipped
        }
        return activeTransport(prefs.syncCarrier).push(snapshot)
    }

    override suspend fun pull(): SyncPullResult {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!SyncGate.isEnabled(
                prefs.syncOptInEnabled,
                prefs.syncFolderUri,
                prefs.syncCarrier,
                prefs.webDavUrl,
            )
        ) {
            return SyncPullResult.Skipped
        }
        return activeTransport(prefs.syncCarrier).pull()
    }

    private fun activeTransport(carrier: SyncCarrier): SyncTransport = when (carrier) {
        SyncCarrier.SAF -> userOwnedStorageSyncTransport
        SyncCarrier.WEBDAV -> webDavSyncTransport
    }
}
