package com.example.lifeos.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.lifeos.domain.backup.BackupEnvelope
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.repository.BackupRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.AutoSyncDecision
import com.example.lifeos.domain.sync.AutoSyncPolicy
import com.example.lifeos.domain.sync.SyncPullResult
import com.example.lifeos.domain.sync.SyncResult
import com.example.lifeos.domain.sync.SyncSnapshot
import com.example.lifeos.domain.sync.SyncTransport
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Opt-in periyodik G1 sync. Gate kapalı / quiet hours / parola yokken dosya I/O yok.
 */
@HiltWorker
class G1AutoSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val preferencesRepository: UserPreferencesRepository,
    private val syncTransport: SyncTransport,
    private val backupRepository: BackupRepository,
    private val syncSecretsStore: SyncSecretsStore,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = preferencesRepository.preferencesFlow.first()
        val decision = AutoSyncPolicy.shouldRun(
            syncOptInEnabled = prefs.syncOptInEnabled,
            syncFolderUri = prefs.syncFolderUri,
            interval = prefs.autoSyncInterval,
            quietHoursEnabled = prefs.quietHoursEnabled,
            quietHoursStart = prefs.quietHoursStart,
            quietHoursEnd = prefs.quietHoursEnd,
            hasPassphrase = syncSecretsStore.hasPassphrase(),
            syncCarrier = prefs.syncCarrier,
            webDavUrl = prefs.webDavUrl,
        )
        return when (decision) {
            AutoSyncDecision.DISABLED,
            AutoSyncDecision.GATE_CLOSED,
            AutoSyncDecision.MISSING_PASSPHRASE,
            -> Result.success()
            AutoSyncDecision.QUIET_HOURS -> Result.retry()
            AutoSyncDecision.RUN -> runSync()
        }
    }

    private suspend fun runSync(): Result {
        val secret = syncSecretsStore.readPassphrase() ?: return Result.success()
        return try {
            when (val pull = syncTransport.pull()) {
                is SyncPullResult.Available -> {
                    val plain = BackupEnvelope.decryptDocument(pull.snapshot.payloadUtf8, secret)
                    backupRepository.restoreSnapshotJson(plain)
                }
                SyncPullResult.Empty,
                SyncPullResult.Skipped,
                -> Unit
                is SyncPullResult.Failed -> return Result.retry()
            }

            val plain = backupRepository.createSnapshotJson()
            val encrypted = BackupEnvelope.encryptDocument(plain, secret)
            when (
                syncTransport.push(
                    SyncSnapshot(
                        payloadUtf8 = encrypted,
                        contentVersion = BackupFormats.VERSION,
                        createdAtEpochMs = System.currentTimeMillis(),
                    ),
                )
            ) {
                SyncResult.Success -> {
                    preferencesRepository.setLastG1SyncAtEpochMillis(System.currentTimeMillis())
                    Result.success()
                }
                SyncResult.Skipped -> Result.success()
                is SyncResult.Failed -> Result.retry()
            }
        } catch (_: Exception) {
            Result.retry()
        } finally {
            secret.fill('\u0000')
        }
    }

    companion object {
        // Fully-qualified Result is androidx.work.ListenableWorker.Result via CoroutineWorker.
    }
}
