package com.example.lifeos.data.sync

import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.SyncGate
import com.example.lifeos.domain.sync.SyncPullResult
import com.example.lifeos.domain.sync.SyncResult
import com.example.lifeos.domain.sync.SyncSnapshot
import com.example.lifeos.domain.sync.SyncTransport
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Opt-in ve eşitleme klasörü hazır değilse I/O yok.
 */
@Singleton
class GatedSyncTransport @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val userOwnedStorageSyncTransport: UserOwnedStorageSyncTransport,
) : SyncTransport {
    override suspend fun isReady(): Boolean =
        isEnabled() && userOwnedStorageSyncTransport.isReady()

    override suspend fun push(snapshot: SyncSnapshot): SyncResult =
        if (isEnabled()) userOwnedStorageSyncTransport.push(snapshot) else SyncResult.Skipped

    override suspend fun pull(): SyncPullResult =
        if (isEnabled()) userOwnedStorageSyncTransport.pull() else SyncPullResult.Skipped

    private suspend fun isEnabled(): Boolean {
        val prefs = preferencesRepository.preferencesFlow.first()
        return SyncGate.isEnabled(prefs.syncOptInEnabled, prefs.syncFolderUri)
    }
}
