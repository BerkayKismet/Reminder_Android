package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Person
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class UndoContactsImportUseCaseTest {

    @Test
    fun `batchId ile eklenen kisileri siler`() = runBlocking {
        val people = FakePersonRepository()
        val tasks = FakeTaskRepository()
        people.insertPerson(Person(displayName = "Manuel"))
        people.insertPerson(
            Person(displayName = "Import", importBatchId = "batch-1", contactsLookupKey = "k"),
        )
        val removed = UndoContactsImportUseCase(people, tasks)("batch-1")
        assertEquals(1, removed)
        assertEquals(1, people.getAllPeople().size)
        assertEquals("Manuel", people.getAllPeople().first().displayName)
    }
}
