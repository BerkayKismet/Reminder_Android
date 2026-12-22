package com.example.lifeos.domain.model

import java.time.LocalDate

/**
 * Yaşam alanı hedefi (Faz J).
 * İsteğe bağlı [projectId] ve/veya [linkedHabitId] ile ilerleme bağlanır.
 */
data class Goal(
    val id: Long = 0,
    val title: String,
    val categoryId: Long,
    val projectId: Long? = null,
    /** Bağlı alışkanlık görev id’si ([LifeItemKind.HABIT]). */
    val linkedHabitId: Long? = null,
    /** 0 = sayısal metrik yok; ilerleme habit/proje/manuel [currentValue] ile. */
    val metricTarget: Int = 0,
    val metricUnit: String? = null,
    val currentValue: Int = 0,
    val period: GoalPeriod = GoalPeriod.MONTHLY,
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
    val progressHistory: List<GoalProgressEntry> = emptyList(),
)
