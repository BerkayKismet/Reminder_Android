package com.example.lifeos.domain.model

import java.time.LocalDate

/**
 * Bir alışkanlığın belirli bir günde tamamlanma kaydı.
 */
data class HabitCompletion(
    val id: Long = 0,
    val habitId: Long,
    val date: LocalDate,
    val completedAt: Long = System.currentTimeMillis(),
    val count: Int = 1,
    val amounts: List<Int> = emptyList(),
    val quickAmount: Int = 0,
)
