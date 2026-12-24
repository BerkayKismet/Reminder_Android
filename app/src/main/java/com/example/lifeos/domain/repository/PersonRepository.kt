package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.Person
import kotlinx.coroutines.flow.Flow

interface PersonRepository {
    fun observeActivePeople(): Flow<List<Person>>
    fun observeAllPeople(): Flow<List<Person>>
    suspend fun getAllPeople(): List<Person>
    suspend fun getPersonById(id: Long): Person?
    suspend fun getPeopleByImportBatchId(batchId: String): List<Person>
    suspend fun getPersonByContactsLookupKey(lookupKey: String): Person?
    suspend fun insertPerson(person: Person): Long
    suspend fun updatePerson(person: Person)
    suspend fun <T> withPersonTransaction(block: suspend () -> T): T
    suspend fun archivePerson(id: Long, archived: Boolean = true)
    suspend fun deletePerson(person: Person)
    suspend fun replaceAllPeople(people: List<Person>)
}
