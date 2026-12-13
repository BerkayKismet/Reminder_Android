package com.example.lifeos.domain.model

import java.time.LocalTime

enum class RoutineSlot {
    MORNING,
    EVENING,
}

data class RoutineItemDraft(
    val title: String,
    val kind: LifeItemKind = LifeItemKind.TASK,
    val habitTargetPerDay: Int = 1,
)

/**
 * Sabah / akşam gibi gün diliminde birden fazla öğe oluşturan rutin şablonu.
 */
data class RoutineTemplate(
    val id: String,
    val slot: RoutineSlot,
    val name: String,
    val defaultNotificationTime: LocalTime,
    val preferredAreaName: String? = null,
    val items: List<RoutineItemDraft>,
)
