package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MergePeopleUseCaseTest {

    @Test
    fun `discard silinir ve gorev baglari keep e tasinir`() = runBlocking {
        val people = FakePersonRepository()
        val tasks = FakeTaskRepository()
        val keepId = people.insertPerson(Person(displayName = "Ali"))
        val discardId = people.insertPerson(
            Person(displayName = "Ali", contactsLookupKey = "c1", notes = "rehber"),
        )
        tasks.insertTask(
            Task(
                title = "Ara",
                date = LocalDate.now(),
                categoryId = 1L,
                personId = discardId,
            ),
        )
        val merged = MergePeopleUseCase(people, tasks)(keepId, discardId)!!
        assertEquals(keepId, merged.id)
        assertEquals("c1", merged.contactsLookupKey)
        assertEquals("rehber", merged.notes)
        assertEquals(1, people.getAllPeople().size)
        assertEquals(keepId, tasks.getAllTasks().first().personId)
        assertNull(people.getPersonById(discardId))
    }
}
