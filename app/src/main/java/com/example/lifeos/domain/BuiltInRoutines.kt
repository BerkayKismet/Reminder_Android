package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RoutineItemDraft
import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.RoutineTemplate
import java.time.LocalTime

/**
 * Yerleşik sabah / akşam rutin şablonları.
 */
object BuiltInRoutines {
    val morning = RoutineTemplate(
        id = "routine_morning",
        slot = RoutineSlot.MORNING,
        name = "Sabah rutini",
        defaultNotificationTime = LocalTime.of(7, 30),
        preferredAreaName = "Kişisel",
        items = listOf(
            RoutineItemDraft(title = "Su iç", kind = LifeItemKind.HABIT, habitTargetPerDay = 1),
            RoutineItemDraft(title = "Hareket / esneme", kind = LifeItemKind.HABIT),
            RoutineItemDraft(title = "Günü gözden geçir", kind = LifeItemKind.TASK),
        ),
    )

    val evening = RoutineTemplate(
        id = "routine_evening",
        slot = RoutineSlot.EVENING,
        name = "Akşam rutini",
        defaultNotificationTime = LocalTime.of(21, 0),
        preferredAreaName = "Kişisel",
        items = listOf(
            RoutineItemDraft(title = "Yarını planla", kind = LifeItemKind.TASK),
            RoutineItemDraft(title = "Ekransız sakinleşme", kind = LifeItemKind.HABIT),
            RoutineItemDraft(title = "Teşekkür notu", kind = LifeItemKind.NOTE),
        ),
    )

    val all: List<RoutineTemplate> = listOf(morning, evening)

    fun bySlot(slot: RoutineSlot): RoutineTemplate =
        all.first { it.slot == slot }
}
