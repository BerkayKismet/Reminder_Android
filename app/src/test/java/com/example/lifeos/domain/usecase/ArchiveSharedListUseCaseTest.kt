package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ArchiveSharedListUseCaseTest {

    @Test
    fun archivesListAndClearsTaskLinks() = runBlocking {
        val lists = FakeSharedListRepository()
        val tasks = FakeTaskRepository()
        val listId = lists.insertSharedList(
            SharedList(displayName = "Ev", inviteCode = "ABCD2345"),
        )
        val linked = tasks.insertTask(
            Task(
                title = "Süt",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                sharedListId = listId,
            )
        )
        val useCase = ArchiveSharedListUseCase(lists, tasks)

        assertTrue(useCase(listId))

        assertTrue(lists.getSharedListById(listId)!!.isArchived)
        assertNull(tasks.getTaskById(linked.id)?.sharedListId)
    }
}
