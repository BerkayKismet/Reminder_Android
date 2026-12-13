package com.example.lifeos.domain.model

/**
 * Yaşam işletim sistemi öğe türü.
 * Room / yedekte [name] string olarak saklanır.
 */
enum class LifeItemKind {
    TASK,
    HABIT,
    EVENT,
    NOTE,
    REMINDER,
    ;

    companion object {
        fun fromStorage(value: String?): LifeItemKind =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TASK
    }
}
