package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHabitStatus
import com.example.lifeos.domain.model.TodayHub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate

class DailyDigestBriefingTest {

    @Test
    fun buildsCountsFromTodayHub() {
        val hub = TodayHub(
            overdueTasks = listOf(
                Task(title = "Late", date = LocalDate.of(2026, 3, 8), categoryId = 1L),
            ),
            todayTasks = listOf(
                Task(title = "Today", date = LocalDate.of(2026, 3, 9), categoryId = 1L),
            ),
            todayEvents = listOf(
                Task(
                    title = "Meeting",
                    date = LocalDate.of(2026, 3, 9),
                    categoryId = 1L,
                    kind = LifeItemKind.EVENT,
                ),
            ),
            inboxNotes = listOf(
                Task(
                    title = "Idea",
                    date = LocalDate.of(2026, 3, 9),
                    categoryId = 1L,
                    kind = LifeItemKind.NOTE,
                ),
            ),
            habits = listOf(
                TodayHabitStatus(
                    habit = Task(
                        title = "Water",
                        date = LocalDate.of(2026, 3, 9),
                        categoryId = 1L,
                        kind = LifeItemKind.HABIT,
                    ),
                    completionCount = 0,
                    targetPerDay = 1,
                ),
            ),
        )

        val briefing = DailyDigestBriefing.from(hub)

        assertEquals(2, briefing.openTaskCount)
        assertEquals(1, briefing.openEventCount)
        assertEquals(1, briefing.pendingHabitCount)
        assertEquals(1, briefing.noteCount)
        assertEquals(5, briefing.totalFocusCount)
        assertFalse(briefing.isEmpty)
        assertEquals(listOf("Late", "Today", "Meeting", "Water", "Idea"), briefing.lines)
    }

    @Test
    fun redactsPrivateTaskTitlesInLines() {
        val hub = TodayHub(
            todayTasks = listOf(
                Task(
                    title = "Gizli",
                    date = LocalDate.of(2026, 3, 9),
                    categoryId = 1L,
                    isPrivate = true,
                ),
                Task(
                    title = "Açık",
                    date = LocalDate.of(2026, 3, 9),
                    categoryId = 1L,
                ),
            ),
        )
        val briefing = DailyDigestBriefing.from(hub, privatePlaceholder = "Özel kayıt")
        assertEquals(2, briefing.openTaskCount)
        assertEquals(listOf("Özel kayıt", "Açık"), briefing.lines)
    }
}
