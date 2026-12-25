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
    fun lowEnergyFilterExcludesUnknownEnergy() {
        val fit = task(1, estimatedMinutes = 10).copy(contextTag = " ENERGY_LOW ")
        val done = fit.copy(id = 2, isStarred = true, isCompleted = true)
        val long = fit.copy(id = 3, estimatedMinutes = 11)
        val high = fit.copy(id = 4, contextTag = ContextTags.ENERGY_HIGH)
        val unknown = fit.copy(id = 5, contextTag = null)
        val noEstimate = fit.copy(id = 6, estimatedMinutes = null)
        val open = listOf(done, long, high, unknown, noEstimate, fit)
        val eligible = TodayFocusRules.eligibleTasks(open)
        val split = TodayFocusRules.split(open, eligible, filter = TodayFocusFilter(ContextTags.ENERGY_LOW))

        assertEquals(listOf(3L, 6L, 1L), split.focus.map(Task::id))
        assertEquals(setOf(2L, 4L, 5L), split.later.map(Task::id).toSet())
    }

    @Test
    fun relaxingEnergyConstraintShowsHigherEnergyWork() {
        val long = task(1, estimatedMinutes = 15).copy(contextTag = ContextTags.ENERGY_LOW)
        val high = task(2, estimatedMinutes = 5).copy(contextTag = ContextTags.ENERGY_HIGH)
        val open = listOf(long, high)
        val narrow = TodayFocusFilter(ContextTags.ENERGY_LOW)

        assertEquals(listOf(long), TodayFocusRules.split(open, filter = narrow).focus)
        assertEquals(listOf(high, long), TodayFocusRules.split(open, filter = TodayFocusFilter()).focus)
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
            filter = TodayFocusFilter(),
        )

        assertEquals(listOf(4L, 2L, 1L), original.focus.map(Task::id))
        assertEquals(listOf(4L, 2L, 3L), reranked.focus.map(Task::id))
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
