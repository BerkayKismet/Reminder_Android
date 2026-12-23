package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.lifeos.data.local.entity.NoteLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteLinkDao {
    @Query("SELECT * FROM note_links ORDER BY noteId, kind, targetId, subtaskId")
    fun observeAll(): Flow<List<NoteLinkEntity>>

    @Query("SELECT * FROM note_links ORDER BY noteId, kind, targetId, subtaskId")
    suspend fun getAll(): List<NoteLinkEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(link: NoteLinkEntity)

    @Delete
    suspend fun delete(link: NoteLinkEntity)
}
