package com.example.lifeos.domain.repository

import com.example.lifeos.domain.backup.PreparedBackup

/**
 * SAF [android.net.Uri] string olarak taşınır; domain Android API’ye bağlanmaz.
 */
interface BackupRepository {
    suspend fun exportToUri(uriString: String)
    suspend fun exportEncryptedToUri(uriString: String, passphrase: CharArray)
    suspend fun exportIcsToUri(uriString: String)
    /** ICS dosyasından EVENT öğeleri üretir; dönen değer eklenen kayıt sayısı. */
    suspend fun importIcsFromUri(uriString: String, defaultCategoryId: Long): Int
    /**
     * Düz JSON veya şifreli zarf. Şifreli dosyada [passphrase] null ise
     * [com.example.lifeos.domain.backup.BackupPassphraseRequiredException].
     */
    suspend fun prepareRestore(uriString: String, passphrase: CharArray? = null): PreparedBackup

    /** Yerel anlık görüntü (düz JSON, içerik [com.example.lifeos.domain.backup.BackupFormats.VERSION]). */
    suspend fun createSnapshotJson(): String

    /** Anlık görüntü gövdesini geri yükler (şifre çözülmüş düz JSON). */
    suspend fun restoreSnapshotJson(json: String): Int
}
