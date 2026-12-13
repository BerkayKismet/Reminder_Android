package com.example.lifeos.domain.model

/**
 * G1 / Faz N sync taşıyıcısı. Yerel-only her zaman mümkün (opt-in kapalı).
 * SAF (DocumentTree) ve WebDAV yan yana; biri seçilir.
 */
enum class SyncCarrier {
    SAF,
    WEBDAV,
    ;

    companion object {
        fun fromStorage(raw: String?): SyncCarrier =
            entries.find { it.name.equals(raw, ignoreCase = true) } ?: SAF
    }
}
