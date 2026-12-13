package com.example.lifeos.domain.model

/** Proje yaşam durumu (Room / yedekte [name]). */
enum class ProjectStatus {
    ACTIVE,
    ON_HOLD,
    DONE,
    ;

    companion object {
        fun fromStorage(value: String?): ProjectStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}
