package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.dao.PersonDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.repository.PersonRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultPersonRepository @Inject constructor(
    private val personDao: PersonDao,
    private val database: TaskDatabase,
) : PersonRepository {

    override fun observeActivePeople(): Flow<List<Person>> =
        personDao.observeActivePeople().map { entities -> entities.map { it.toDomain() } }

    override fun observeAllPeople(): Flow<List<Person>> =
        personDao.observeAllPeople().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllPeople(): List<Person> =
        personDao.getAllPeople().map { it.toDomain() }

    override suspend fun getPersonById(id: Long): Person? =
        personDao.getPersonById(id)?.toDomain()

    override suspend fun getPeopleByImportBatchId(batchId: String): List<Person> =
        personDao.getPeopleByImportBatchId(batchId).map { it.toDomain() }

    override suspend fun getPersonByContactsLookupKey(lookupKey: String): Person? =
        personDao.getPersonByContactsLookupKey(lookupKey)?.toDomain()

    override suspend fun insertPerson(person: Person): Long =
        personDao.insertPerson(person.toEntity())

    override suspend fun updatePerson(person: Person) =
        personDao.updatePerson(person.toEntity())

    override suspend fun <T> withPersonTransaction(block: suspend () -> T): T =
        database.withTransaction(block)

    override suspend fun archivePerson(id: Long, archived: Boolean) =
        personDao.updateArchived(id, archived)

    override suspend fun deletePerson(person: Person) =
        personDao.deletePerson(person.toEntity())

    override suspend fun replaceAllPeople(people: List<Person>) {
        personDao.deleteAllPeople()
        if (people.isNotEmpty()) {
            personDao.insertPeople(people.map { it.toEntity() })
        }
    }
}
