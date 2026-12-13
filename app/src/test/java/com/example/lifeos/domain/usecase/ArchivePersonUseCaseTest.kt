package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ArchivePersonUseCaseTest {

    @Test
    fun archivesPersonAndClearsTaskLinks() = runBlocking {
        val people = FakePersonRepository()
        val tasks = FakeTaskRepository()
        val personId = people.insertPerson(Person(displayName = "Anne"))
        val linked = tasks.insertTask(
            Task(
                title = "Ara",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                personId = personId,
            )
        )
        val useCase = ArchivePersonUseCase(people, tasks)

        assertTrue(useCase(personId))

        assertTrue(people.getPersonById(personId)!!.isArchived)
        assertNull(tasks.getTaskById(linked.id)?.personId)
    }
}
