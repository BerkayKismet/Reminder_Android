package com.example.lifeos.data.sync

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.SyncPullResult
import com.example.lifeos.domain.sync.SyncResult
import com.example.lifeos.domain.sync.SyncSnapshot
import com.example.lifeos.domain.sync.SyncTransport
import com.example.lifeos.domain.sync.SyncTransportId
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Kullanıcının SAF DocumentTree klasörüne şifreli sync dosyası yazar/okur.
 * Klasör Google Drive / Nextcloud / yerel olabilir — uygulama vendor API’si kullanmaz.
 */
@Singleton
class UserOwnedStorageSyncTransport @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository,
) : SyncTransport {
    override val id: SyncTransportId = SyncTransportId.USER_OWNED_STORAGE

    override suspend fun isReady(): Boolean {
        val uri = folderUri() ?: return false
        val tree = DocumentFile.fromTreeUri(context, uri.toUri()) ?: return false
        return tree.canWrite()
    }

    override suspend fun push(snapshot: SyncSnapshot): SyncResult {
        val uri = folderUri() ?: return SyncResult.Skipped
        val tree = DocumentFile.fromTreeUri(context, uri.toUri())
            ?: return SyncResult.Failed("Sync klasörü açılamadı")
        if (!tree.canWrite()) {
            return SyncResult.Failed("Sync klasörüne yazılamıyor")
        }
        return try {
            val existing = tree.findFile(BackupFormats.SYNC_FILE_NAME)
            val target = existing
                ?: tree.createFile(BackupFormats.MIME_TYPE, BackupFormats.SYNC_FILE_NAME)
                ?: return SyncResult.Failed("Sync dosyası oluşturulamadı")
            context.contentResolver.openOutputStream(target.uri, "wt")?.use { output ->
                output.write(snapshot.payloadUtf8.toByteArray(Charsets.UTF_8))
            } ?: return SyncResult.Failed("Sync dosyası yazılamadı")
            SyncResult.Success
        } catch (error: Exception) {
            SyncResult.Failed(error.message ?: "Sync push failed")
        }
    }

    override suspend fun pull(): SyncPullResult {
        val uri = folderUri() ?: return SyncPullResult.Skipped
        val tree = DocumentFile.fromTreeUri(context, uri.toUri())
            ?: return SyncPullResult.Failed("Sync klasörü açılamadı")
        val file = tree.findFile(BackupFormats.SYNC_FILE_NAME)
            ?: return SyncPullResult.Empty
        return try {
            val bytes = context.contentResolver.openInputStream(file.uri)?.use { it.readBytes() }
                ?: return SyncPullResult.Failed("Sync dosyası okunamadı")
            val payload = bytes.toString(Charsets.UTF_8)
            val modified = file.lastModified()
            SyncPullResult.Available(
                SyncSnapshot(
                    payloadUtf8 = payload,
                    contentVersion = BackupFormats.VERSION,
                    createdAtEpochMs = if (modified > 0L) {
                        modified
                    } else {
                        System.currentTimeMillis()
                    },
                ),
            )
        } catch (error: Exception) {
            SyncPullResult.Failed(error.message ?: "Sync pull failed")
        }
    }

    fun takePersistablePermission(treeUriString: String) {
        val uri = treeUriString.toUri()
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, flags)
    }

    /** S8: kalıcı izin ve yazılabilirlik; dosya I/O yapmadan. */
    fun hasUsableFolderAccess(treeUriString: String?): Boolean {
        val raw = treeUriString?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val uri = raw.toUri()
        val hasPersisted = context.contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == uri &&
                permission.isReadPermission &&
                permission.isWritePermission
        }
        if (!hasPersisted) return false
        val tree = DocumentFile.fromTreeUri(context, uri) ?: return false
        return tree.exists() && tree.canWrite()
    }

    private suspend fun folderUri(): String? =
        userPreferencesRepository.preferencesFlow.first().syncFolderUri
}
