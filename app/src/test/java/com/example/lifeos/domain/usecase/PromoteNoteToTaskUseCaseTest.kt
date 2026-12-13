package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate

class PromoteNoteToTaskUseCaseTest {

    @Test
    fun promotesNoteToTaskOnGivenDate() = runBlocking {
        val repository = FakeTaskRepository()
        val note = repository.insertTask(
            Task(
                title = "Idea",
                description = "turn into task",
                date = LocalDate.of(2026, 1, 1),
                categoryId = 1L,
                kind = LifeItemKind.NOTE,
                hasNotification = false,
            )
        )
        val useCase = PromoteNoteToTaskUseCase(repository)
        val targetDate = LocalDate.of(2026, 3, 9)

        val promoted = useCase(note.id, targetDate)

        requireNotNull(promoted)
        assertEquals(LifeItemKind.TASK, promoted.kind)
        assertEquals(targetDate, promoted.date)
        assertEquals("Idea", promoted.title)
        assertFalse(promoted.hasNotification)
        assertEquals(LifeItemKind.TASK, repository.getTaskById(note.id)?.kind)
    }

    @Test
    fun returnsNullForNonNote() = runBlocking {
        val repository = FakeTaskRepository()
        val task = repository.insertTask(
            Task(
                title = "Regular",
                date = LocalDate.of(2026, 3, 9),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
            )
        )
        val useCase = PromoteNoteToTaskUseCase(repository)

        assertNull(useCase(task.id))
    }
}
