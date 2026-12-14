package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class CopyTaskUseCaseTest {

    @Test
    fun copiesToNewDateWithFreshSubtasksWithoutHistory() = runBlocking {
        val repository = FakeTaskRepository()
        val source = Task(
            id = 0,
            title = "Haftalık alışveriş",
            description = "Market",
            date = LocalDate.of(2026, 3, 10),
            isCompleted = true,
            isRepeating = true,
            repeatInterval = 1,
            repeatType = RepeatType.WEEKLY,
            notificationTime = LocalTime.of(18, 0),
            hasNotification = true,
            categoryId = 1L,
            seriesId = 99L,
            rescheduleCount = 3,
            subtasks = listOf(
                SubTask(id = "old-1", title = "Süt", isCompleted = true),
                SubTask(id = "old-2", title = "Ekmek", isCompleted = true),
            ),
        )
        val inserted = repository.insertTask(source)
        repository.updateTask(inserted.copy(seriesId = 99L))

        val useCase = CopyTaskUseCase(repository)
        val target = LocalDate.of(2026, 3, 17)
        val copied = useCase(inserted.id, target)

        assertNotNull(copied)
        requireNotNull(copied)
        assertNotEquals(inserted.id, copied.id)
        assertEquals(target, copied.date)
        assertEquals("Haftalık alışveriş", copied.title)
        assertFalse(copied.isCompleted)
        assertFalse(copied.isRepeating)
        assertNull(copied.seriesId)
        assertEquals(0, copied.rescheduleCount)
        assertEquals(2, copied.subtasks.size)
        assertEquals(listOf("Süt", "Ekmek"), copied.subtasks.map { it.title })
        assertTrue(copied.subtasks.none { it.isCompleted })
        assertTrue(copied.subtasks.none { it.id.startsWith("old-") })

        val original = repository.getTaskById(inserted.id)
        assertNotNull(original)
        requireNotNull(original)
        assertTrue(original.isCompleted)
        assertEquals(99L, original.seriesId)
        assertEquals(3, original.rescheduleCount)
        assertEquals(2, repository.tasks.count { it.title == "Haftalık alışveriş" })
    }

    @Test
    fun returnsNullForMissingOrArchived() = runBlocking {
        val repository = FakeTaskRepository()
        val useCase = CopyTaskUseCase(repository)
        assertNull(useCase(taskId = 404L, targetDate = LocalDate.of(2026, 1, 1)))

        val archived = repository.insertTask(
            Task(
                title = "Arşiv",
                date = LocalDate.of(2026, 1, 2),
                categoryId = 1L,
                isArchived = true,
            ),
        )
        assertNull(useCase(archived.id, LocalDate.of(2026, 1, 3)))
    }
}
