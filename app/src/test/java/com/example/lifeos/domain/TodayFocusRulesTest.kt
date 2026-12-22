package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TodayFocusRulesTest {

    @Test
    fun split_keepsTopNByScore() {
        val a = task(1)
        val b = task(2, estimatedMinutes = 5)
        val c = task(3, starred = true)
        val d = task(4)
        val split = TodayFocusRules.split(listOf(a, b, c, d), limit = 3)
        assertEquals(3, split.focus.size)
        assertEquals(1, split.later.size)
        assertEquals(3L, split.focus.first().id)
        assertTrue(split.focus.any { it.id == 2L })
        assertEquals(1, split.later.size)
    }

    @Test
    fun split_empty() {
        val split = TodayFocusRules.split(emptyList())
        assertTrue(split.focus.isEmpty())
        assertTrue(split.later.isEmpty())
    }

    @Test
    fun tenMinutesAndLowEnergyExcludeUnknownEstimatesAndOpenPrerequisites() {
        val fit = task(1, estimatedMinutes = 10).copy(contextTag = " ENERGY_LOW ")
        val blocked = fit.copy(id = 2, isStarred = true, additionalPrerequisiteIds = listOf(8))
        val long = fit.copy(id = 3, estimatedMinutes = 11)
        val high = fit.copy(id = 4, contextTag = ContextTags.ENERGY_HIGH)
        val unknown = fit.copy(id = 5, contextTag = null)
        val noEstimate = fit.copy(id = 6, estimatedMinutes = null)
        val open = listOf(blocked, long, high, unknown, noEstimate, fit)
        val prerequisites = TodayFocusRules.openPrerequisites(open, open + task(8).copy(date = null))
        val eligible = TodayFocusRules.eligibleTasks(open, prerequisites)
        val split = TodayFocusRules.split(open, eligible, filter = TodayFocusFilter(10, ContextTags.ENERGY_LOW))

        assertEquals(listOf(1L), split.focus.map(Task::id))
        assertEquals(setOf(2L, 3L, 4L, 5L, 6L), split.later.map(Task::id).toSet())
    }

    @Test
    fun relaxingEitherConstraintCanRecoverFromNoMatches() {
        val long = task(1, estimatedMinutes = 15).copy(contextTag = ContextTags.ENERGY_LOW)
        val high = task(2, estimatedMinutes = 5).copy(contextTag = ContextTags.ENERGY_HIGH)
        val open = listOf(long, high)
        val narrow = TodayFocusFilter(10, ContextTags.ENERGY_LOW)

        assertTrue(TodayFocusRules.split(open, filter = narrow).focus.isEmpty())
        assertEquals(listOf(long), TodayFocusRules.split(open, filter = narrow.copy(maxMinutes = null)).focus)
        assertEquals(listOf(high), TodayFocusRules.split(open, filter = narrow.copy(maxEnergy = null)).focus)
    }

    @Test
    fun pinsKeepSelectionOrderThroughRankAndFilterChanges() {
        val first = task(1, estimatedMinutes = 5)
        val second = task(2, estimatedMinutes = 30)
        val suggested = task(3, estimatedMinutes = 6)
        val replacement = task(4, estimatedMinutes = 8)
        val pins = listOf(4L, 2L)

        val original = TodayFocusRules.split(listOf(first, second, suggested, replacement), pinnedIds = pins)
        val reranked = TodayFocusRules.split(
            listOf(suggested.copy(isStarred = true), first, second, replacement),
            pinnedIds = pins,
            filter = TodayFocusFilter(maxMinutes = 10),
        )

        assertEquals(listOf(4L, 2L, 1L), original.focus.map(Task::id))
        assertEquals(listOf(4L, 2L, 3L), reranked.focus.map(Task::id))
    }

    @Test
    fun pinnedTaskCanRejoinAfterPrerequisiteIsCompleted() {
        val prerequisite = task(8).copy(date = null)
        val pinned = task(1).copy(blockedByTaskId = prerequisite.id)
        val open = listOf(pinned, task(2))
        val blocked = TodayFocusRules.eligibleTasks(open, TodayFocusRules.openPrerequisites(open, open + prerequisite))
        val unblocked = TodayFocusRules.eligibleTasks(
            open,
            TodayFocusRules.openPrerequisites(open, open + prerequisite.copy(isCompleted = true)),
        )

        assertEquals(listOf(2L), TodayFocusRules.split(open, blocked, pinnedIds = listOf(1L)).focus.map(Task::id))
        assertEquals(listOf(1L, 2L), TodayFocusRules.split(open, unblocked, pinnedIds = listOf(1L)).focus.map(Task::id))
    }

    private fun task(
        id: Long,
        starred: Boolean = false,
        estimatedMinutes: Int? = null,
    ) = Task(
        id = id,
        title = "t$id",
        date = LocalDate.of(2026, 12, 13),
        categoryId = 1L,
        isStarred = starred,
        estimatedMinutes = estimatedMinutes,
    )
}
