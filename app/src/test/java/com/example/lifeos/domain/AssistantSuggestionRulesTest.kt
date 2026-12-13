package com.example.lifeos.domain

import com.example.lifeos.domain.model.RoutineSlot
import com.example.lifeos.domain.model.TaskTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class AssistantSuggestionRulesTest {

    private val templates = listOf(
        TaskTemplate(id = "a", name = "Alışveriş", title = "Alışveriş", builtIn = true),
        TaskTemplate(id = "b", name = "Toplantı", title = "Toplantı", builtIn = true),
        TaskTemplate(id = "c", name = "Özel", title = "Özel", builtIn = false),
    )

    @Test
    fun morningSuggestsMorningRoutine() {
        val suggestions = AssistantSuggestionRules.suggest(
            now = LocalTime.of(8, 0),
            templates = templates,
            maxTemplates = 2,
        )
        assertTrue(suggestions.first() is AssistantSuggestion.Routine)
        assertEquals(
            RoutineSlot.MORNING,
            (suggestions.first() as AssistantSuggestion.Routine).slot,
        )
        assertEquals(3, suggestions.size)
    }

    @Test
    fun middayOmitsRoutine() {
        val suggestions = AssistantSuggestionRules.suggest(
            now = LocalTime.of(14, 0),
            templates = templates,
            maxTemplates = 1,
        )
        assertEquals(1, suggestions.size)
        assertTrue(suggestions.first() is AssistantSuggestion.Template)
    }
}
