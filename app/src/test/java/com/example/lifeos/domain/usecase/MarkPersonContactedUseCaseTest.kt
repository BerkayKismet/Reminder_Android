package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.model.Person
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

        assertEquals(on, updated?.lastContactAt)
        assertEquals(on, people.getPersonById(id)?.lastContactAt)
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
