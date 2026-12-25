package com.example.lifeos.domain.sync

interface SyncSettingsGateway {
    fun takeFolderPermission(uri: String)
    fun saveAutoSyncPassphrase(passphrase: CharArray)
    fun clearAutoSyncPassphrase()
    suspend fun rescheduleAutoSync()
}
