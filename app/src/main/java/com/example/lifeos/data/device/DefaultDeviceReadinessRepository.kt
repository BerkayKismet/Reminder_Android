package com.example.lifeos.data.device

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.example.lifeos.data.sync.SyncSecretsStore
import com.example.lifeos.data.sync.UserOwnedStorageSyncTransport
import com.example.lifeos.domain.calendar.DeviceCalendarGateway
import com.example.lifeos.domain.device.DeviceAccessSnapshot
import com.example.lifeos.domain.health.HealthConnectGateway
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.DeviceReadinessRepository
import com.example.lifeos.notification.canDeliverTaskReminders
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

@Singleton
class DefaultDeviceReadinessRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storage: UserOwnedStorageSyncTransport,
    private val secrets: SyncSecretsStore,
    private val calendar: DeviceCalendarGateway,
    private val health: HealthConnectGateway,
) : DeviceReadinessRepository {
    private val store = context.getSharedPreferences("device_check", Context.MODE_PRIVATE)
    private val pending = MutableStateFlow(store.getBoolean(KEY_PENDING, false))

    override val checkPending = pending.asStateFlow()

    override fun setCheckPending(pending: Boolean) {
        store.edit { putBoolean(KEY_PENDING, pending) }
        this.pending.value = pending
    }

    override suspend fun accessSnapshot(preferences: UserPreferences): DeviceAccessSnapshot =
        withContext(Dispatchers.IO) {
            DeviceAccessSnapshot(
                notificationsAllowed = canDeliverTaskReminders(context),
                exactAlarmsAllowed = context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms(),
                foregroundLocationAllowed = granted(Manifest.permission.ACCESS_FINE_LOCATION),
                backgroundLocationAllowed = granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
                bluetoothAllowed = granted(Manifest.permission.BLUETOOTH_CONNECT),
                calendarAllowed = calendar.canRead(),
                // Kapalı entegrasyonda dış veriye erişilmez.
                healthAllowed = preferences.healthConnectEnabled && healthAllowed(),
                syncFolderUsable = usable(preferences.syncFolderUri),
                versionedFolderUsable = usable(preferences.versionedBackupFolderUri),
                hasWebDavPassword = secrets.hasWebDavPassword(),
            )
        }

    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private suspend fun healthAllowed(): Boolean = try {
        health.isAvailable() && health.hasReadPermission()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        false
    }

    private fun usable(uri: String?): Boolean =
        runCatching { storage.hasUsableFolderAccess(uri) }.getOrDefault(false)

    private companion object {
        const val KEY_PENDING = "pending"
    }
}
