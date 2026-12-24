package com.example.lifeos.domain

import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.repository.PersonRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Use case testleri için bellek içi [PersonRepository]. */
class FakePersonRepository : PersonRepository {
    override suspend fun <T> withPersonTransaction(block: suspend () -> T): T = block()
    private val people = mutableListOf<Person>()
    private val flow = MutableStateFlow<List<Person>>(emptyList())
    private var nextId = 1L

    private fun publish() {
        flow.value = people.sortedBy { it.displayName }
    }

    override fun observeActivePeople(): Flow<List<Person>> =
        MutableStateFlow(people.filter { !it.isArchived }.sortedBy { it.displayName })

    override fun observeAllPeople(): Flow<List<Person>> = flow

    override suspend fun getAllPeople(): List<Person> = people.toList()

    override suspend fun getPersonById(id: Long): Person? = people.find { it.id == id }

    override suspend fun getPeopleByImportBatchId(batchId: String): List<Person> =
        people.filter { it.importBatchId == batchId }

    override suspend fun getPersonByContactsLookupKey(lookupKey: String): Person? =
        people.find { it.contactsLookupKey == lookupKey }

    override suspend fun insertPerson(person: Person): Long {
        val id = if (person.id == 0L) nextId++ else person.id
        people.removeAll { it.id == id }
        people += person.copy(id = id)
        publish()
        return id
    }

    override suspend fun updatePerson(person: Person) {
        people.removeAll { it.id == person.id }
        people += person
        publish()
    }

    override suspend fun archivePerson(id: Long, archived: Boolean) {
        val index = people.indexOfFirst { it.id == id }
        if (index >= 0) {
            people[index] = people[index].copy(isArchived = archived)
            publish()
        }
    }

    override suspend fun deletePerson(person: Person) {
        people.removeAll { it.id == person.id }
        publish()
    }

    override suspend fun replaceAllPeople(people: List<Person>) {
        this.people.clear()
        this.people += people
        nextId = (people.maxOfOrNull { it.id } ?: 0L) + 1L
        publish()
    }
}
