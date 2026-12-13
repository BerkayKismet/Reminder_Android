package com.example.lifeos.domain

import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.TaskTemplate
import java.time.LocalTime

sealed interface AssistantSuggestion {
    val id: String

    data class Routine(
        val slot: RoutineSlot,
        override val id: String = "routine_${slot.name.lowercase()}",
    ) : AssistantSuggestion

    data class Template(
        val templateId: String,
        val label: String,
        override val id: String = "template_$templateId",
    ) : AssistantSuggestion
}

/**
 * On-device asistan önerileri: saate göre rutin + şablonlar (bulut yok).
 */
object AssistantSuggestionRules {
    fun suggest(
        now: LocalTime = LocalTime.now(),
        templates: Collection<TaskTemplate>,
        maxTemplates: Int = 2,
    ): List<AssistantSuggestion> {
        val routine = when (now.hour) {
            in 5..11 -> AssistantSuggestion.Routine(RoutineSlot.MORNING)
            in 18..23 -> AssistantSuggestion.Routine(RoutineSlot.EVENING)
            else -> null
        }
        val templateSuggestions = templates
            .asSequence()
            .sortedWith(
                compareByDescending<TaskTemplate> { it.builtIn }
                    .thenBy { it.name.lowercase() },
            )
            .take(maxTemplates.coerceAtLeast(0))
            .map {
                AssistantSuggestion.Template(
                    templateId = it.id,
                    label = it.name,
                )
            }
            .toList()
        return buildList {
            routine?.let(::add)
            addAll(templateSuggestions)
        }
    }
}
