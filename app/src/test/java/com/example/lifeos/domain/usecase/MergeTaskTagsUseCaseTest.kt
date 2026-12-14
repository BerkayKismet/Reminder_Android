package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MergeTaskTagsUseCaseTest {

    @Test
    fun merge_updatesMatchingTasksWithoutDuplicatingRecords() = runBlocking {
        val repo = FakeTaskRepository()
        val both = repo.insertTask(sample(listOf("telefon", "okul")))
        val onlyPhone = repo.insertTask(sample(listOf("Telefon")))
        repo.insertTask(sample(listOf("ev")))

        val useCase = MergeTaskTagsUseCase(repo)
        val result = useCase(from = "telefon", into = "okul")!!

        assertEquals(2, result.affectedCount)
        assertEquals(3, repo.getAllTasks().size)
        assertEquals(listOf("okul"), repo.getTaskById(both.id)!!.tags)
        assertEquals(listOf("okul"), repo.getTaskById(onlyPhone.id)!!.tags)
    }

    @Test
    fun merge_sameIdentityReturnsNull() = runBlocking {
        val repo = FakeTaskRepository()
        repo.insertTask(sample(listOf("okul")))
        assertNull(MergeTaskTagsUseCase(repo)(from = "okul", into = "OKUL"))
    }

    private fun sample(tags: List<String>): Task = Task(
        title = "görev",
        date = LocalDate.of(2026, 3, 14),
        categoryId = 1L,
        kind = LifeItemKind.TASK,
        tags = tags,
    )
}
