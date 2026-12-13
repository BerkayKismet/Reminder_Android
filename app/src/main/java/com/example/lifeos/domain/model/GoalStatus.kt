package com.example.lifeos.domain.model

/** Hedef yaşam durumu (Room / yedekte [name]). */
enum class GoalStatus {
    ACTIVE,
    PAUSED,
    ACHIEVED,
    ABANDONED,
    ;

    companion object {
        fun fromStorage(value: String?): GoalStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}
