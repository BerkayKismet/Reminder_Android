package com.example.lifeos.domain.sync

import com.example.lifeos.domain.backup.BackupEnvelope
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.repository.BackupRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.usecase.BuildSyncConflictPreviewUseCase
import java.security.MessageDigest
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class EncryptedSnapshotSync @Inject constructor(
    private val transport: SyncTransport,
    private val backup: BackupRepository,
    private val preferences: UserPreferencesRepository,
    private val checkpoints: SyncCheckpointStore,
    private val buildPreview: BuildSyncConflictPreviewUseCase,
) {
    private val mutex = Mutex()

    /** Periodic uploads never restore local data. Unknown remote changes need manual review. */
    suspend fun uploadAutomatically(passphrase: CharArray): SyncResult =
        upload(passphrase, automatic = true)

    suspend fun uploadManually(passphrase: CharArray): SyncResult =
        upload(passphrase, automatic = false)

    private suspend fun upload(passphrase: CharArray, automatic: Boolean): SyncResult =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val destination = destinationFingerprint() ?: return@withLock SyncResult.Skipped
                val plain = backup.createSnapshotJson()
                val payload = BackupEnvelope.encryptDocument(plain, passphrase)
                if (automatic) {
                    val checkpoint = checkpoints.readSyncCheckpoint()
                    when (val remote = transport.pull()) {
                        is SyncPullResult.Available -> {
                            if (fingerprint(destination, remote.snapshot.payloadUtf8) != checkpoint) {
                                return@withLock SyncResult.Skipped
                            }
                        }
                        SyncPullResult.Empty -> Unit
                        SyncPullResult.Skipped -> return@withLock SyncResult.Skipped
                        is SyncPullResult.Failed -> return@withLock SyncResult.Failed(remote.reason)
                    }
                }
                if (destinationFingerprint() != destination) return@withLock SyncResult.Skipped
                val now = System.currentTimeMillis()
                val result = transport.push(SyncSnapshot(payload, BackupFormats.VERSION, now))
                when (result) {
                    SyncResult.Success ->
                        checkpoints.recordSyncCheckpoint(fingerprint(destination, payload), now)
                    is SyncResult.Failed -> recordAccessFailure(now)
                    SyncResult.Skipped -> Unit
                }
                result
            }
        }

    suspend fun preparePull(passphrase: CharArray): PreparedSyncPull =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val destination = destinationFingerprint()
                    ?: return@withLock PreparedSyncPull.Skipped
                when (val result = transport.pull()) {
                    SyncPullResult.Empty -> PreparedSyncPull.Empty
                    SyncPullResult.Skipped -> PreparedSyncPull.Skipped
                    is SyncPullResult.Failed -> {
                        recordAccessFailure(System.currentTimeMillis())
                        PreparedSyncPull.Failed
                    }
                    is SyncPullResult.Available -> {
                        if (destinationFingerprint() != destination) {
                            return@withLock PreparedSyncPull.Skipped
                        }
                        val snapshot = result.snapshot
                        val plain = BackupEnvelope.decryptDocument(snapshot.payloadUtf8, passphrase)
                        PreparedSyncPull.Ready(
                            preview = buildPreview(snapshot, plain),
                            plainJson = plain,
                            destinationFingerprint = destination,
                            snapshotFingerprint = fingerprint(destination, snapshot.payloadUtf8),
                        )
                    }
                }
            }
        }

    suspend fun confirmPull(prepared: PreparedSyncPull.Ready): Int? =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (destinationFingerprint() != prepared.destinationFingerprint) {
                    return@withLock null
                }
                val count = backup.restoreSnapshotJson(prepared.plainJson)
                checkpoints.recordSyncCheckpoint(
                    prepared.snapshotFingerprint,
                    System.currentTimeMillis(),
                )
                count
            }
        }

    private suspend fun recordAccessFailure(nowEpochMillis: Long) {
        val prefs = preferences.preferencesFlow.first()
        val stamps = SyncConnectionRules.timestampsAfterSyncFailure(
            lastSuccessAtEpochMillis = prefs.lastG1SyncAtEpochMillis,
            nowEpochMillis = nowEpochMillis,
        )
        preferences.setLastSyncErrorAtEpochMillis(stamps.lastErrorAtEpochMillis)
    }

    private suspend fun destinationFingerprint(): String? {
        val prefs = preferences.preferencesFlow.first()
        if (!prefs.syncOptInEnabled) return null
        return when (prefs.syncCarrier) {
            SyncCarrier.SAF -> prefs.syncFolderUri?.let { fingerprint("SAF", it) }
            SyncCarrier.WEBDAV -> prefs.webDavUrl?.let {
                fingerprint("WEBDAV", fingerprint(it, prefs.webDavUsername.orEmpty()))
            }
        }
    }

    private fun fingerprint(prefix: String, value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(prefix.toByteArray(Charsets.UTF_8))
        digest.update(0.toByte())
        return Base64.getEncoder().encodeToString(digest.digest(value.toByteArray(Charsets.UTF_8)))
    }
}

sealed interface PreparedSyncPull {
    data object Empty : PreparedSyncPull
    data object Skipped : PreparedSyncPull
    data object Failed : PreparedSyncPull

    class Ready internal constructor(
        val preview: SyncConflictPreview,
        internal val plainJson: String,
        internal val destinationFingerprint: String,
        internal val snapshotFingerprint: String,
    ) : PreparedSyncPull
}
