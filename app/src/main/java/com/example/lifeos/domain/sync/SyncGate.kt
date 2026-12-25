package com.example.lifeos.domain.sync

/**
 * Opt-in kapalı veya eşitleme klasörü seçilmemişse yazmaz.
 */
object SyncGate {
    fun isEnabled(optIn: Boolean, folderUri: String?): Boolean =
        optIn && !folderUri.isNullOrBlank()
}
