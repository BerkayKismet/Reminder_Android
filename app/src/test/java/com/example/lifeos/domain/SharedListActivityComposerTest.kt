package com.example.lifeos.domain

import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SharedListActivityComposerTest {

    @Test
    fun compose_emptyLists_returnsEmptyBoard() {
        val board = SharedListActivityComposer.compose(
            lists = emptyList(),
            tasksByListId = emptyMap(),
        )
        assertTrue(board.openItems.isEmpty())
        assertTrue(board.recentCompleted.isEmpty())
        assertTrue(board.listActivities.isEmpty())
    }

    @Test
    fun compose_capsRecentCompletedAndPicksLatestTitle() {
        val list = SharedList(id = 1L, displayName = "Ev", inviteCode = "HOME1234")
        val tasks = listOf(
            Task(
                id = 1L,
                title = "Eski",
                date = LocalDate.now(),
                categoryId = 1L,
                sharedListId = 1L,
                isCompleted = true,
                createdAt = 10L,
            ),
            Task(
                id = 2L,
                title = "Yeni",
                date = LocalDate.now(),
                categoryId = 1L,
                sharedListId = 1L,
                isCompleted = true,
                createdAt = 30L,
            ),
            Task(
                id = 3L,
                title = "Açık",
                date = LocalDate.now(),
                categoryId = 1L,
                sharedListId = 1L,
                createdAt = 20L,
            ),
        )
        val board = SharedListActivityComposer.compose(
            lists = listOf(list),
            tasksByListId = mapOf(1L to tasks),
            maxRecentCompleted = 1,
        )
        assertEquals(1, board.openItems.size)
        assertEquals("Açık", board.openItems.first().task.title)
        assertEquals(1, board.recentCompleted.size)
        assertEquals("Yeni", board.recentCompleted.first().task.title)
        assertEquals("Yeni", board.listActivities.single().latestTitle)
        assertEquals(1, board.listActivities.single().openCount)
        assertEquals(2, board.listActivities.single().completedCount)
    }
}
