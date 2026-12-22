package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ToggleSubTaskUseCaseTest {

    @Test
    fun completingLastSubtaskMarksTaskCompleted() = runBlocking {
        val repository = FakeTaskRepository()
        val task = repository.insertTask(
            Task(
                title = "Pack",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                isCompleted = false,
                subtasks = listOf(
                    SubTask(id = "a", title = "Shirt", isCompleted = true),
                    SubTask(id = "b", title = "Pants", isCompleted = false),
                ),
            )
        )
        val useCase = ToggleSubTaskUseCase(repository)

        val result = useCase(task.id, "b", isCompleted = true)

        assertTrue(result.task!!.isCompleted)
        assertTrue(result.task!!.subtasks.all { it.isCompleted })
    }

    @Test
    fun uncompletingSubtaskClearsTaskCompletion() = runBlocking {
        val repository = FakeTaskRepository()
        val task = repository.insertTask(
            Task(
                title = "Pack",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                isCompleted = true,
                subtasks = listOf(
                    SubTask(id = "a", title = "Shirt", isCompleted = true),
                    SubTask(id = "b", title = "Pants", isCompleted = true),
                ),
            )
        )
        val useCase = ToggleSubTaskUseCase(repository)

        val result = useCase(task.id, "a", isCompleted = false)

        assertFalse(result.task!!.isCompleted)
        assertEquals(
            listOf(false, true),
            result.task!!.subtasks.map { it.isCompleted },
        )
    }

    @Test
    fun missingTaskReturnsNull() = runBlocking {
        val useCase = ToggleSubTaskUseCase(FakeTaskRepository())
        val result = useCase(taskId = 99L, subTaskId = "x", isCompleted = true)
        assertNull(result.task)
    }

    @Test
    fun completingLastSubtaskBlockedKeepsParentOpen() = runBlocking {
        val repository = FakeTaskRepository()
        val blocker = repository.insertTask(
            Task(
                title = "Blocker",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                isCompleted = false,
            ),
        )
        val task = repository.insertTask(
            Task(
                title = "Pack",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                isCompleted = false,
                blockedByTaskId = blocker.id,
                subtasks = listOf(
                    SubTask(id = "a", title = "Shirt", isCompleted = true),
                    SubTask(id = "b", title = "Pants", isCompleted = false),
                ),
            ),
        )
        val useCase = ToggleSubTaskUseCase(repository)

        val result = useCase(task.id, "b", isCompleted = true)

        assertTrue(result.isBlocked)
        assertEquals(blocker.id, result.blockingTasks.single().id)
        assertFalse(result.task!!.isCompleted)
        assertTrue(result.task!!.subtasks.all { it.isCompleted })
    }
}
