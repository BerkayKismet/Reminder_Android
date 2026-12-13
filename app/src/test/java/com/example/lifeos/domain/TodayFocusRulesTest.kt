package com.example.lifeos.domain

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
