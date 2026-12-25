package com.example.lifeos.domain

import com.example.lifeos.domain.model.DecisionEntry
import com.example.lifeos.domain.model.DecisionNote
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class EveningWindDownRulesTest {

    private val today = LocalDate.of(2026, 12, 13)

    @Test
    fun combinesReasonsForFirstEventAndIncludesDueFollowUps() {
        val tomorrow = today.plusDays(1)
        val firstEvent = Task(
            id = 10, title = "İlk etkinlik", categoryId = 1, date = tomorrow,
            kind = LifeItemKind.EVENT, planTime = LocalTime.of(9, 0),
            decisionNote = DecisionNote(decisions = listOf(DecisionEntry(id = "d", text = "Hazırlık", taskId = 1))),
        )
        val laterEvent = firstEvent.copy(id = 11, planTime = LocalTime.NOON)
        val preparation = Task(id = 1, title = "Hazırlık", categoryId = 1, deadlineDate = tomorrow)
        val followUp = Task(
            id = 2, title = "Yanıtı takip et", categoryId = 1, date = tomorrow, personId = 7,
            gtdStatus = GtdStatus.WAITING,
        )
        val decision = preparation.copy(id = 3, deadlineDate = null, decisionSourceId = firstEvent.id)
        val tasks = listOf(
            laterEvent, firstEvent, preparation, followUp, decision,
            preparation.copy(id = 4, deadlineDate = null),
            preparation.copy(id = 5, isCompleted = true),
            preparation.copy(id = 6, deadlineDate = tomorrow.plusDays(1)),
            followUp.copy(id = 7, date = today, planTime = LocalTime.of(20, 0)),
            followUp.copy(id = 8, date = tomorrow.plusDays(1)),
        )

        val suggestions = EveningWindDownRules.preparations(tasks, today)

        assertEquals(listOf(1L, 3L, 2L), suggestions.map { it.task.id })
        assertEquals(
            setOf(EveningPreparationReason.FIRST_EVENT, EveningPreparationReason.DEADLINE),
            suggestions.first().reasons,
        )
        assertEquals(firstEvent.title, suggestions.first().eventTitle)
        assertEquals(setOf(EveningPreparationReason.FOLLOW_UP), suggestions.last().reasons)
    }

    @Test
    fun offersAfterSixWithOpenWork() {
        assertTrue(
            EveningWindDownRules.shouldOffer(
                hasOpenWork = true,
                dismissedEpochDay = null,
                today = today,
                now = LocalTime.of(18, 0),
            ),
        )
    }

    @Test
    fun hidesBeforeSixOrWhenDismissedOrIdle() {
        assertFalse(
            EveningWindDownRules.shouldOffer(
                hasOpenWork = true,
                dismissedEpochDay = null,
                today = today,
                now = LocalTime.of(17, 59),
            ),
        )
        assertFalse(
            EveningWindDownRules.shouldOffer(
                hasOpenWork = false,
                dismissedEpochDay = null,
                today = today,
                now = LocalTime.of(20, 0),
            ),
        )
        assertFalse(
            EveningWindDownRules.shouldOffer(
                hasOpenWork = true,
                dismissedEpochDay = today.toEpochDay(),
                today = today,
                now = LocalTime.of(20, 0),
            ),
        )
    }
}
