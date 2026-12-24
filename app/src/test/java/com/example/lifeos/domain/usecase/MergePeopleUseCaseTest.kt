package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.PersonSpecialDay
import com.example.lifeos.domain.model.PersonSpecialDayKind
import com.example.lifeos.domain.model.PrivateGiftIdea
import com.example.lifeos.domain.model.annualSpecialDays
import java.time.MonthDay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MergePeopleUseCaseTest {

    @Test
    fun mergingPeoplePreservesSpecialDaysAndPrivateGifts() = runBlocking {
        val people = FakePersonRepository()
        val day = PersonSpecialDay(PersonSpecialDayKind.ANNIVERSARY, MonthDay.of(6, 10))
        val gift = PrivateGiftIdea("Kitap", "120.30".toBigDecimal(), purchased = true)
        val keep = people.insertPerson(Person(displayName = "Ada", specialDays = listOf(day)))
        val discard = people.insertPerson(Person(
            displayName = "Ada",
            specialDays = listOf(day),
            privateGiftIdeas = listOf(gift),
        ))
        val merged = requireNotNull(MergePeopleUseCase(people, FakeTaskRepository())(keep, discard))
        assertEquals(listOf(day), merged.annualSpecialDays())
        assertEquals(listOf(gift), merged.privateGiftIdeas)
    }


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
