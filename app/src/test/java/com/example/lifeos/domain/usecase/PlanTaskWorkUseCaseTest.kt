package com.example.lifeos.domain.usecase

import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.TaskPlanningRules
import com.example.lifeos.domain.TaskPlanningRules.Suggestion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanTaskWorkUseCaseTest {
    private val today = LocalDate.of(2026, 12, 22)
    private val tasks = FakeTaskRepository()
    private val plan = PlanTaskWorkUseCase(tasks)

    @Test
    fun suggestsNewTimeOnlyForFrequentlyPostponedEligibleWork() {
        val source = Task(title = "Report", categoryId = 1, estimatedMinutes = 90, rescheduleCount = 2)
        assertEquals(Suggestion.CHANGE_TIME, TaskPlanningRules.suggestion(source, hasParts = false))
        assertNull(TaskPlanningRules.suggestion(source, hasParts = true))
        assertNull(TaskPlanningRules.suggestion(source.copy(rescheduleCount = 1), hasParts = false))
        assertNull(TaskPlanningRules.suggestion(source.copy(kind = LifeItemKind.HABIT), hasParts = false))
        assertNull(TaskPlanningRules.suggestion(source.copy(isRepeating = true), hasParts = false))
        assertNull(TaskPlanningRules.suggestion(source.copy(isCompleted = true), hasParts = false))
    }

    @Test
    fun mutingOnlyChangesSuggestionPreference() = runBlocking {
        val source = tasks.insertTask(
            Task(title = "Call", categoryId = 1, date = today, rescheduleCount = 2),
        )
        val slot = TaskPlanningRules.alternateSlot(source, today.atTime(10, 0))
        assertTrue(plan.mute(source.id, Suggestion.CHANGE_TIME))
        val saved = checkNotNull(tasks.getTaskById(source.id))

        assertEquals(source.copy(mutedPlanningSuggestion = Suggestion.CHANGE_TIME.name), saved)
        assertEquals(saved, saved.toEntity().toDomain())
        assertNull(TaskPlanningRules.suggestion(saved, hasParts = false))
        assertNull(plan.applyAlternateSlot(source.id, slot, today.atTime(10, 0)))
    }

    @Test
    fun appliesOnlyCurrentAlternateTimeAndKeepsNotificationDisabled() = runBlocking {
        val source = tasks.insertTask(
            Task(title = "Call", categoryId = 1, date = today, hasNotification = false, rescheduleCount = 2),
        )
        val now = today.atTime(20, 0)
        val slot = TaskPlanningRules.alternateSlot(source, now)
        assertEquals(today.plusDays(1).atTime(19, 0), slot)
        assertNull(plan.applyAlternateSlot(source.id, slot.minusDays(1), now))
        assertEquals(source, tasks.getTaskById(source.id))

        val move = checkNotNull(plan.applyAlternateSlot(source.id, slot, now))
        val result = move.after
        assertEquals(today.plusDays(1), result.date)
        assertEquals(LocalTime.of(19, 0), result.planTime)
        assertFalse(result.hasNotification)
        assertEquals(3, result.rescheduleCount)
        assertNull(plan.applyAlternateSlot(source.id, slot, now))
        assertEquals(source, RescheduleTaskDateUseCase(tasks).undoPlanBlockMove(move))
    }
}
