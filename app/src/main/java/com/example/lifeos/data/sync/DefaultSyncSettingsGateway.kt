package com.example.lifeos.data.sync

import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.SyncSettingsGateway
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class DefaultSyncSettingsGateway @Inject constructor(
    private val preferences: UserPreferencesRepository,
    private val storage: UserOwnedStorageSyncTransport,
    private val secrets: SyncSecretsStore,
    private val scheduler: G1AutoSyncScheduler,
) : SyncSettingsGateway {
    override fun takeFolderPermission(uri: String) = storage.takePersistablePermission(uri)

    override fun hasWebDavPassword(): Boolean = secrets.hasWebDavPassword()

    override fun saveWebDavPassword(password: CharArray) = secrets.saveWebDavPassword(password)

    override fun clearWebDavPassword() = secrets.clearWebDavPassword()

    override fun saveAutoSyncPassphrase(passphrase: CharArray) = secrets.savePassphrase(passphrase)

    override fun clearAutoSyncPassphrase() = secrets.clearPassphrase()

    override suspend fun rescheduleAutoSync() {
        scheduler.sync(preferences.preferencesFlow.first(), secrets.hasPassphrase())
    }
}
