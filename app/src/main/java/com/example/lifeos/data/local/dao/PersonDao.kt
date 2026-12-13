package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.lifeos.data.local.entity.PersonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM people WHERE isArchived = 0 ORDER BY displayName ASC")
    fun observeActivePeople(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people ORDER BY displayName ASC")
    fun observeAllPeople(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people ORDER BY displayName ASC")
    suspend fun getAllPeople(): List<PersonEntity>

    @Query("SELECT * FROM people WHERE id = :id LIMIT 1")
    suspend fun getPersonById(id: Long): PersonEntity?

    @Query("SELECT * FROM people WHERE importBatchId = :batchId")
    suspend fun getPeopleByImportBatchId(batchId: String): List<PersonEntity>

    @Query("SELECT * FROM people WHERE contactsLookupKey = :lookupKey LIMIT 1")
    suspend fun getPersonByContactsLookupKey(lookupKey: String): PersonEntity?

    @Insert
    suspend fun insertPerson(person: PersonEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeople(people: List<PersonEntity>)

    @Update
    suspend fun updatePerson(person: PersonEntity)

    @Query("UPDATE people SET isArchived = :archived WHERE id = :id")
    suspend fun updateArchived(id: Long, archived: Boolean)

    @Delete
    suspend fun deletePerson(person: PersonEntity)

    @Query("DELETE FROM people")
    suspend fun deleteAllPeople()
}
