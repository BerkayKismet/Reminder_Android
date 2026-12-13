package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.contacts.ContactsGateway
import com.example.lifeos.domain.contacts.DeviceContact
import com.example.lifeos.domain.model.Person
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportContactsUseCaseTest {

    @Test
    fun `permission yoksa null doner`() = runBlocking {
        val useCase = ImportContactsUseCase(
            contactsGateway = FakeContactsGateway(hasPermission = false),
            personRepository = FakePersonRepository(),
        )
        assertNull(useCase())
    }

    @Test
    fun `lookupKey varsa atlar ve yeni kisileri ekler`() = runBlocking {
        val repo = FakePersonRepository()
        repo.insertPerson(
            Person(displayName = "Ali", contactsLookupKey = "key-ali"),
        )
        val useCase = ImportContactsUseCase(
            contactsGateway = FakeContactsGateway(
                contacts = listOf(
                    DeviceContact(lookupKey = "key-ali", displayName = "Ali"),
                    DeviceContact(lookupKey = "key-ayse", displayName = "Ayşe"),
                ),
            ),
            personRepository = repo,
        )
        val result = useCase()!!
        assertEquals(1, result.importedCount)
        assertEquals(1, result.skippedExistingLookup)
        assertTrue(result.batchId.isNotBlank())
        assertEquals(2, repo.getAllPeople().size)
    }

    @Test
    fun `ayni isimde yerel kisi varsa merge adayi doner`() = runBlocking {
        val repo = FakePersonRepository()
        repo.insertPerson(Person(displayName = "Ali"))
        val useCase = ImportContactsUseCase(
            contactsGateway = FakeContactsGateway(
                contacts = listOf(DeviceContact(lookupKey = "k1", displayName = "Ali")),
            ),
            personRepository = repo,
        )
        val result = useCase()!!
        assertEquals(1, result.importedCount)
        assertEquals(1, result.mergeCandidates.size)
        assertEquals("Ali", result.mergeCandidates.first().displayName)
    }
}

private class FakeContactsGateway(
    private val hasPermission: Boolean = true,
    private val contacts: List<DeviceContact> = emptyList(),
) : ContactsGateway {
    override suspend fun hasPermission(): Boolean = hasPermission
    override suspend fun listContacts(): List<DeviceContact> = contacts
}
