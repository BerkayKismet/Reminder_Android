package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ToggleTaskCompletionBlockedTest {

    @Test
    fun completingBlockedTaskReturnsWarningWithoutUpdating() = runBlocking {
        val repository = FakeTaskRepository()
        val blocker = repository.insertTask(
            Task(
                title = "Önce bu",
                date = LocalDate.of(2026, 4, 1),
                categoryId = 1,
            ),
        )
        val blocked = repository.insertTask(
            Task(
                title = "Sonra bu",
                date = LocalDate.of(2026, 4, 2),
                categoryId = 1,
                blockedByTaskId = blocker.id,
            ),
        )
        val useCase = ToggleTaskCompletionUseCase(repository)

        val result = useCase(blocked.id, isCompleted = true)

        assertTrue(result.isBlocked)
        assertNotNull(result.blockingTask)
        assertEquals(blocker.id, result.blockingTask!!.id)
        assertFalse(result.isCompleted)
        assertFalse(repository.getTaskById(blocked.id)!!.isCompleted)
    }

    @Test
    fun forceBlockedCompletesDespiteOpenBlocker() = runBlocking {
        val repository = FakeTaskRepository()
        val blocker = repository.insertTask(
            Task(
                title = "Önce bu",
                date = LocalDate.of(2026, 4, 1),
                categoryId = 1,
            ),
        )
        val blocked = repository.insertTask(
            Task(
                title = "Sonra bu",
                date = LocalDate.of(2026, 4, 2),
                categoryId = 1,
                blockedByTaskId = blocker.id,
            ),
        )
        val useCase = ToggleTaskCompletionUseCase(repository)

        val result = useCase(blocked.id, isCompleted = true, forceBlocked = true)

        assertNull(result.blockingTask)
        assertTrue(result.isCompleted)
        assertTrue(repository.getTaskById(blocked.id)!!.isCompleted)
    }
}
