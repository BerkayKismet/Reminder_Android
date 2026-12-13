package com.example.lifeos.domain.sync

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Varsayılan taşıyıcı: ağ yok, push/pull atlanır.
 * Opt-in açık olsa bile G1b bağlanana kadar no-op kalır.
 */
@Singleton
class NoOpSyncTransport @Inject constructor() : SyncTransport {
    override val id: SyncTransportId = SyncTransportId.NO_OP

    override suspend fun isReady(): Boolean = false

    override suspend fun push(snapshot: SyncSnapshot): SyncResult = SyncResult.Skipped

    override suspend fun pull(): SyncPullResult = SyncPullResult.Skipped
}
