package com.example.lifeos.domain.repository

import com.example.lifeos.domain.backup.IcsImportPreview
import com.example.lifeos.domain.backup.IcsImportResult
import com.example.lifeos.domain.backup.PreparedBackup
import com.example.lifeos.domain.backup.VersionedBackupCopy

/**
 * SAF [android.net.Uri] string olarak taşınır; domain Android API’ye bağlanmaz.
 */
interface BackupRepository {
    suspend fun exportToUri(uriString: String)
    suspend fun exportEncryptedToUri(uriString: String, passphrase: CharArray)
    suspend fun exportIcsToUri(uriString: String)
    suspend fun prepareIcsImport(uriString: String): IcsImportPreview
    suspend fun confirmIcsImport(preview: IcsImportPreview, defaultCategoryId: Long): IcsImportResult
    /**
     * Düz JSON veya şifreli zarf. Şifreli dosyada [passphrase] null ise
     * [com.example.lifeos.domain.backup.BackupPassphraseRequiredException].
     */
    suspend fun prepareRestore(uriString: String, passphrase: CharArray? = null): PreparedBackup

    /** Yerel anlık görüntü (düz JSON, içerik [com.example.lifeos.domain.backup.BackupFormats.VERSION]). */
    suspend fun createSnapshotJson(): String

    /** Anlık görüntü gövdesini geri yükler (şifre çözülmüş düz JSON). */
    suspend fun restoreSnapshotJson(json: String): Int

    /** S6: seçili klasördeki tarihli şifreli kopyalar (yeniden eskiye). */
    suspend fun listVersionedBackups(folderUriString: String): List<VersionedBackupCopy>

    /**
     * S6: klasöre yeni tarihli şifreli kopya yazar, okuyup doğrular.
     * Doğrulama başarısızsa yalnızca yeni dosya silinir; önceki kopyalar korunur.
     */
    suspend fun exportVerifiedVersionedEncrypted(
        folderUriString: String,
        passphrase: CharArray,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): VersionedBackupCopy

    fun takeVersionedBackupFolderPermission(folderUriString: String)
}
