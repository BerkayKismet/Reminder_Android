package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class IncrementRescheduleCountUseCaseTest {

    @Test
    fun incrementsRescheduleCount() = runBlocking {
        val tasks = FakeTaskRepository()
        val task = tasks.insertTask(
            Task(
                title = "Randevu",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                rescheduleCount = 2,
            ),
        )
        val useCase = IncrementRescheduleCountUseCase(tasks)

        val updated = useCase(task.id)

        assertEquals(3, updated?.rescheduleCount)
        assertEquals(3, tasks.getTaskById(task.id)?.rescheduleCount)
    }

    @Test
    fun missingTask_returnsNull() = runBlocking {
        val useCase = IncrementRescheduleCountUseCase(FakeTaskRepository())
        assertNull(useCase(42L))
    }
}
