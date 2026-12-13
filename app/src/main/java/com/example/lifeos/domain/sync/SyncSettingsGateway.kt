package com.example.lifeos.domain.sync

interface SyncSettingsGateway {
    fun takeFolderPermission(uri: String)
    fun hasWebDavPassword(): Boolean
    fun saveWebDavPassword(password: CharArray)
    fun clearWebDavPassword()
    fun saveAutoSyncPassphrase(passphrase: CharArray)
    fun clearAutoSyncPassphrase()
    suspend fun rescheduleAutoSync()
}
