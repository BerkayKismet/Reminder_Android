package com.example.lifeos.domain.model

/** Varlık kartında izlenen tarih; her tür için tek bir hatırlatma görevi tutulur. */
enum class AssetDateKind {
    RETURN,
    WARRANTY,
    RENEWAL,

    /** Bakım defterinin tek açık işi; tarihi kartta elle girilmez. */
    MAINTENANCE,
    ;

    companion object {
        fun fromStorage(value: String?): AssetDateKind? = entries.firstOrNull { it.name == value }
    }
}
