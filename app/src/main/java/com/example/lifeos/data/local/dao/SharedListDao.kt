package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.lifeos.data.local.entity.SharedListEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SharedListDao {
    @Query("SELECT * FROM shared_lists WHERE isArchived = 0 ORDER BY displayName ASC")
    fun observeActiveSharedLists(): Flow<List<SharedListEntity>>

    @Query("SELECT * FROM shared_lists ORDER BY displayName ASC")
    fun observeAllSharedLists(): Flow<List<SharedListEntity>>

    @Query("SELECT * FROM shared_lists ORDER BY displayName ASC")
    suspend fun getAllSharedLists(): List<SharedListEntity>

    @Query("SELECT * FROM shared_lists WHERE id = :id LIMIT 1")
    suspend fun getSharedListById(id: Long): SharedListEntity?

    @Query("SELECT * FROM shared_lists WHERE inviteCode = :inviteCode LIMIT 1")
    suspend fun getSharedListByInviteCode(inviteCode: String): SharedListEntity?

    @Insert
    suspend fun insertSharedList(list: SharedListEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSharedLists(lists: List<SharedListEntity>)

    @Update
    suspend fun updateSharedList(list: SharedListEntity)

    @Query("UPDATE shared_lists SET isArchived = :archived WHERE id = :id")
    suspend fun updateArchived(id: Long, archived: Boolean)

    @Delete
    suspend fun deleteSharedList(list: SharedListEntity)

    @Query("DELETE FROM shared_lists")
    suspend fun deleteAllSharedLists()
}
