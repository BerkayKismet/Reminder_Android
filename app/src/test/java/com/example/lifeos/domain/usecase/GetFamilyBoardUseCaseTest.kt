package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GetFamilyBoardUseCaseTest {

    @Test
    fun `yalnizca acik paylasilan isleri listeler`() = runBlocking {
        val lists = FakeSharedListRepository()
        val tasks = FakeTaskRepository()
        val listId = lists.insertSharedList(
            SharedList(displayName = "Alışveriş", inviteCode = "ABCD2345"),
        )
        tasks.insertTask(
            Task(
                title = "Süt",
                date = LocalDate.now(),
                categoryId = 1L,
                sharedListId = listId,
                createdAt = 100L,
            ),
        )
        tasks.insertTask(
            Task(
                title = "Tamam",
                date = LocalDate.now(),
                categoryId = 1L,
                sharedListId = listId,
                isCompleted = true,
                createdAt = 200L,
            ),
        )
        tasks.insertTask(
            Task(title = "Kişisel", date = LocalDate.now(), categoryId = 1L),
        )

        val board = GetFamilyBoardUseCase(lists, tasks)()
        assertEquals(1, board.openItems.size)
        assertEquals("Süt", board.openItems.first().task.title)
        assertEquals(listId, board.openItems.first().sharedList.id)
        assertEquals(1, board.recentCompleted.size)
        assertEquals("Tamam", board.recentCompleted.first().task.title)
        assertEquals(1, board.listActivities.size)
        assertEquals(1, board.listActivities.first().openCount)
        assertEquals(1, board.listActivities.first().completedCount)
        assertEquals("Tamam", board.listActivities.first().latestTitle)
    }

    @Test
    fun `arsivli liste panoya girmez`() = runBlocking {
        val lists = FakeSharedListRepository()
        val tasks = FakeTaskRepository()
        val listId = lists.insertSharedList(
            SharedList(
                displayName = "Eski",
                inviteCode = "ZZZZ9999",
                isArchived = true,
            ),
        )
        tasks.insertTask(
            Task(
                title = "Gizli",
                date = LocalDate.now(),
                categoryId = 1L,
                sharedListId = listId,
            ),
        )

        val board = GetFamilyBoardUseCase(lists, tasks)()
        assertTrue(board.openItems.isEmpty())
        assertTrue(board.recentCompleted.isEmpty())
        assertTrue(board.listActivities.isEmpty())
    }
}
