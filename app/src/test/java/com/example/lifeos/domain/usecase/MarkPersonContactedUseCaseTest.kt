package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.ContactDueCalculator
import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.model.Person
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MarkPersonContactedUseCaseTest {

    @Test
    fun updatesLastContactDate() = runBlocking {
        val people = FakePersonRepository()
        val id = people.insertPerson(Person(displayName = "Ali"))
        val useCase = MarkPersonContactedUseCase(people)
        val on = LocalDate.of(2026, 3, 9)

        val updated = useCase(id, on)

        assertEquals(on, updated?.latestContactDate)
        assertEquals(on, people.getPersonById(id)?.latestContactDate)
    }

    @Test
    fun undoRestoresDueSuggestionWithLegacyDate() = runBlocking {
        val today = LocalDate.of(2026, 3, 9)
        val earlier = today.minusDays(14)
        val people = FakePersonRepository()
        val id = people.insertPerson(
            Person(displayName = "Ali", lastContactAt = earlier, preferredContactEveryDays = 7),
        )
        val useCase = MarkPersonContactedUseCase(people)
        val updated = requireNotNull(useCase(id, today, "  Telefon  "))
        assertFalse(ContactDueCalculator.isDue(updated, today))
        assertEquals("Telefon", updated.contactHistory.single().note)

        val reverted = requireNotNull(useCase.undo(id, updated.contactHistory.single().id))
        assertEquals(earlier, reverted.latestContactDate)
        assertTrue(ContactDueCalculator.isDue(reverted, today))
        assertEquals(reverted, useCase.undo(id, updated.contactHistory.single().id))
    }

    @Test
    fun backdatedContactAndUndoKeepOtherEntries() = runBlocking {
        val today = LocalDate.of(2026, 3, 9)
        val yesterday = today.minusDays(1)
        val people = FakePersonRepository()
        val id = people.insertPerson(Person(displayName = "Ali"))
        val useCase = MarkPersonContactedUseCase(people)
        val marked = requireNotNull(useCase(id, today))
        assertEquals(marked, useCase(id, today))

        assertEquals(today, useCase(id, yesterday, "Kahve")?.latestContactDate)
        val afterUndo = requireNotNull(useCase.undo(id, marked.contactHistory.single().id))
        assertEquals(yesterday, afterUndo.latestContactDate)
        assertEquals("Kahve", afterUndo.contactHistory.single().note)
    }

    @Test
    fun archivedPerson_unchanged() = runBlocking {
        val people = FakePersonRepository()
        val id = people.insertPerson(
            Person(
                displayName = "Eski",
                isArchived = true,
                lastContactAt = LocalDate.of(2025, 1, 1),
            ),
        )
        val useCase = MarkPersonContactedUseCase(people)

        val result = useCase(id, LocalDate.of(2026, 3, 9))

        assertEquals(LocalDate.of(2025, 1, 1), result?.lastContactAt)
    }

    @Test
    fun missingPerson_returnsNull() = runBlocking {
        val useCase = MarkPersonContactedUseCase(FakePersonRepository())
        assertNull(useCase(99L))
    }
}
