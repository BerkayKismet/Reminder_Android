package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.lifeos.data.local.entity.PersonalRoutineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalRoutineDao {
    @Query("SELECT * FROM personal_routines ORDER BY id")
    fun observeAll(): Flow<List<PersonalRoutineEntity>>

    @Query("SELECT * FROM personal_routines ORDER BY id")
    suspend fun getAll(): List<PersonalRoutineEntity>

    @Query("SELECT * FROM personal_routines WHERE id = :id")
    suspend fun get(id: Long): PersonalRoutineEntity?

    @Insert
    suspend fun insert(routine: PersonalRoutineEntity): Long

    @Insert
    suspend fun insertAll(routines: List<PersonalRoutineEntity>)

    @Update
    suspend fun update(routine: PersonalRoutineEntity)

    @Query("DELETE FROM personal_routines")
    suspend fun deleteAll()
}
