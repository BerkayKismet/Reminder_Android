package com.example.lifeos.domain.model

/**
 * Health Connect’ten gelen ince habit bağlamı (opt-in; kapalıyken boş).
 */
data class HealthHabitContext(
    val enabled: Boolean = false,
    val stepsToday: Long? = null,
    val permissionNeeded: Boolean = false,
)
