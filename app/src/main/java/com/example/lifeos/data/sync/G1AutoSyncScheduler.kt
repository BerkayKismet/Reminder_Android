package com.example.lifeos.data.sync

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.sync.SyncGate
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class G1AutoSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun sync(preferences: UserPreferences, hasPassphrase: Boolean) {
        val workManager = WorkManager.getInstance(context)
        val enabled = preferences.autoSyncInterval.isEnabled &&
            SyncGate.isEnabled(
                preferences.syncOptInEnabled,
                preferences.syncFolderUri,
            ) &&
            hasPassphrase
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val hours = preferences.autoSyncInterval.hours.coerceAtLeast(
            AutoSyncInterval.EVERY_6_HOURS.hours,
        )
        val request = PeriodicWorkRequestBuilder<G1AutoSyncWorker>(hours, TimeUnit.HOURS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    companion object {
        const val UNIQUE_WORK_NAME = "g1_auto_sync"
    }
}
