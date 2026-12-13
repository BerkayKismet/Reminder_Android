package com.example.lifeos.domain.model

/**
 * Varlık türü. Room / yedekte [name] string olarak saklanır.
 */
enum class AssetType {
    VEHICLE,
    PET,
    PLANT,
    HOME,
    OTHER,
    ;

    companion object {
        fun fromStorage(value: String?): AssetType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OTHER
    }
}
