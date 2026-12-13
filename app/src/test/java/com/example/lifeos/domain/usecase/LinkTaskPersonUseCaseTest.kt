package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LinkTaskPersonUseCaseTest {

    @Test
    fun linksTaskToActivePerson() = runBlocking {
        val people = FakePersonRepository()
        val tasks = FakeTaskRepository()
        val personId = people.insertPerson(Person(displayName = "Arkadaş"))
        val task = tasks.insertTask(
            Task(
                title = "Kahve",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.EVENT,
            )
        )
        val useCase = LinkTaskPersonUseCase(tasks, people)

        val linked = useCase(task.id, personId)

        assertEquals(personId, linked?.personId)
        assertEquals(personId, tasks.getTaskById(task.id)?.personId)
    }

    @Test
    fun rejectsLinkForNoteKind() = runBlocking {
        val people = FakePersonRepository()
        val tasks = FakeTaskRepository()
        val personId = people.insertPerson(Person(displayName = "Anne"))
        val note = tasks.insertTask(
            Task(
                title = "Fikir",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.NOTE,
                hasNotification = false,
            )
        )
        val useCase = LinkTaskPersonUseCase(tasks, people)

        val result = useCase(note.id, personId)

        assertNull(result?.personId)
        assertNull(tasks.getTaskById(note.id)?.personId)
    }

    @Test
    fun rejectsLinkToArchivedPerson() = runBlocking {
        val people = FakePersonRepository()
        val tasks = FakeTaskRepository()
        val personId = people.insertPerson(Person(displayName = "Eski", isArchived = true))
        val task = tasks.insertTask(
            Task(
                title = "Görev",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
            )
        )
        val useCase = LinkTaskPersonUseCase(tasks, people)

        assertNull(useCase(task.id, personId)?.personId)
    }
}
