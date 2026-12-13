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

class ToggleTaskCompletionUseCaseTest {

    @Test
    fun completingTaskWithoutSubtasksOnlyUpdatesFlag() = runBlocking {
        val repository = FakeTaskRepository()
        val task = repository.insertTask(
            Task(
                title = "Call",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                isCompleted = false,
            )
        )
        val useCase = ToggleTaskCompletionUseCase(repository)

        val result = useCase(task.id, isCompleted = true)

        assertTrue(result.isCompleted)
        assertTrue(result.task!!.isCompleted)
        assertTrue(result.task!!.subtasks.isEmpty())
    }

    @Test
    fun completingTaskMarksAllSubtasks() = runBlocking {
        val repository = FakeTaskRepository()
        val task = repository.insertTask(
            Task(
                title = "Errands",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                subtasks = listOf(
                    SubTask(id = "a", title = "Bank", isCompleted = false),
                    SubTask(id = "b", title = "Post", isCompleted = true),
                ),
            )
        )
        val useCase = ToggleTaskCompletionUseCase(repository)

        val result = useCase(task.id, isCompleted = true)

        assertTrue(result.task!!.isCompleted)
        assertTrue(result.task!!.subtasks.all { it.isCompleted })
    }

    @Test
    fun uncompletingTaskClearsAllSubtasks() = runBlocking {
        val repository = FakeTaskRepository()
        val task = repository.insertTask(
            Task(
                title = "Errands",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                isCompleted = true,
                subtasks = listOf(
                    SubTask(id = "a", title = "Bank", isCompleted = true),
                    SubTask(id = "b", title = "Post", isCompleted = true),
                ),
            )
        )
        val useCase = ToggleTaskCompletionUseCase(repository)

        val result = useCase(task.id, isCompleted = false)

        assertFalse(result.task!!.isCompleted)
        assertEquals(listOf(false, false), result.task!!.subtasks.map { it.isCompleted })
    }

    @Test
    fun missingTaskReturnsNullTask() = runBlocking {
        val useCase = ToggleTaskCompletionUseCase(FakeTaskRepository())
        val result = useCase(taskId = 42L, isCompleted = true)
        assertNull(result.task)
        assertTrue(result.isCompleted)
    }
}
