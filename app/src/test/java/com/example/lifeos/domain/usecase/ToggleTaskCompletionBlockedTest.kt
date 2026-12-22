package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        val second = repository.insertTask(Task(title = "İkinci", categoryId = 1))
        val blocked = repository.insertTask(
            Task(
                title = "Sonra bu",
                date = LocalDate.of(2026, 4, 2),
                categoryId = 1,
                blockedByTaskId = blocker.id,
                additionalPrerequisiteIds = listOf(second.id),
            ),
        )
        val useCase = ToggleTaskCompletionUseCase(repository)

        val result = useCase(blocked.id, isCompleted = true)

        assertTrue(result.isBlocked)
        assertFalse(result.isCompleted)
        assertFalse(repository.getTaskById(blocked.id)!!.isCompleted)
        assertEquals(listOf(blocker.id, second.id), result.blockingTasks.map(Task::id))
        useCase(blocker.id, isCompleted = true)
        assertEquals(listOf(second.id), useCase(blocked.id, true).blockingTasks.map(Task::id))
        useCase(second.id, isCompleted = true)
        assertTrue(useCase(blocked.id, true).isCompleted)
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

        assertTrue(result.blockingTasks.isEmpty())
        assertTrue(result.isCompleted)
        assertTrue(repository.getTaskById(blocked.id)!!.isCompleted)
    }
}
