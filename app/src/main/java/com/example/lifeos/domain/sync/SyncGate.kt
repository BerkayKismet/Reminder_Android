package com.example.lifeos.domain.sync

import com.example.lifeos.domain.model.SyncCarrier

/**
 * Opt-in kapalı veya seçili taşıyıcı yapılandırılmamışsa ağ/SAF/WebDAV yazmaz.
 */
object SyncGate {
    fun isEnabled(
        optIn: Boolean,
        folderUri: String?,
        syncCarrier: SyncCarrier = SyncCarrier.SAF,
        webDavUrl: String? = null,
    ): Boolean {
        if (!optIn) return false
        return when (syncCarrier) {
            SyncCarrier.SAF -> !folderUri.isNullOrBlank()
            SyncCarrier.WEBDAV -> !webDavUrl.isNullOrBlank()
        }
    }

    /** Geriye dönük: yalnızca SAF klasörü. */
    fun isEnabled(optIn: Boolean, folderUri: String?): Boolean =
        isEnabled(optIn, folderUri, SyncCarrier.SAF, null)
}
