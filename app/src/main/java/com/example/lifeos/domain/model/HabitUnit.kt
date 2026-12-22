package com.example.lifeos.domain.model

enum class HabitUnit {
    COUNT,
    PAGE,
    MINUTE;

    companion object {
        fun from(value: String): HabitUnit = entries.firstOrNull { it.name == value } ?: COUNT
    }
}
