package com.example.lifeos.domain.model

enum class PlaceKind {
    HOME,
    WORK,
    CUSTOM,
    ;

    companion object {
        fun fromStorage(value: String?): PlaceKind =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CUSTOM
    }
}
