package com.example.lifeos.domain.sync

/**
 * Vendor kilitsiz süreklilik taşıması (G1).
 * Varsayılan kurulumda ağ yok; gerçek taşıyıcı G1b’de bağlanır.
 */
interface SyncTransport {
    val id: SyncTransportId

    /** Opt-in kapalıysa veya taşıyıcı yapılandırılmamışsa false. */
    suspend fun isReady(): Boolean

    /**
     * Yerel anlık görüntüyü uzak depoya yazar.
     * No-op taşıyıcı [SyncResult.Skipped] döner; ağ çağrısı yapmaz.
     */
    suspend fun push(snapshot: SyncSnapshot): SyncResult

    /** Uzaktan anlık görüntü çeker; yoksa null. */
    suspend fun pull(): SyncPullResult
}

enum class SyncTransportId {
    /** Ağ yok — G1a varsayılan. */
    NO_OP,

    /** G1b: kullanıcının SAF DocumentTree deposu. */
    USER_OWNED_STORAGE,

    /** Faz N: kullanıcının WebDAV deposu (Nextcloud vb.). */
    WEBDAV,

    /** Bilinçli sınırlı: sistem Auto Backup (uygulama kontrolünde değil). */
    ANDROID_AUTO_BACKUP,
}

data class SyncSnapshot(
    /** Şifreli veya düz yedek gövdesi (G0 zarfı tercih). */
    val payloadUtf8: String,
    val contentVersion: Int,
    val createdAtEpochMs: Long,
)

sealed interface SyncResult {
    data object Success : SyncResult
    data object Skipped : SyncResult
    data class Failed(val reason: String) : SyncResult
}

sealed interface SyncPullResult {
    data class Available(val snapshot: SyncSnapshot) : SyncPullResult
    data object Empty : SyncPullResult
    data object Skipped : SyncPullResult
    data class Failed(val reason: String) : SyncPullResult
}
