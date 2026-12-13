package com.example.lifeos.domain.sync

/** Stores the fingerprint of the last snapshot sent to or accepted from a sync destination. */
interface SyncCheckpointStore {
    suspend fun readSyncCheckpoint(): String?
    suspend fun recordSyncCheckpoint(fingerprint: String, epochMillis: Long)
}
