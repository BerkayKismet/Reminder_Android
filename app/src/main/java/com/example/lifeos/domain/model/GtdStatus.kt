package com.example.lifeos.domain.model

/**
 * GTD durumu. `scheduled` ayrı enum değeri değil:
 * [Task.date] dolu (tarihli) ve durum NEXT/WAITING iken scheduled yüzeyi.
 * Tarihsiz kayıtlar gelen kutusunda kalır (T1).
 */
enum class GtdStatus {
    INBOX,
    NEXT,
    WAITING,
    SOMEDAY,
    ;

    companion object {
        fun fromStorage(value: String?): GtdStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: INBOX
    }
}
