package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.lifeos.data.local.entity.AttachmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE taskId = :taskId ORDER BY createdAt DESC")
    fun observeForTask(taskId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE personId = :personId ORDER BY createdAt DESC")
    fun observeForPerson(personId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE assetId = :assetId ORDER BY createdAt DESC")
    fun observeForAsset(assetId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeForProject(projectId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments ORDER BY createdAt DESC")
    fun observeAllAttachments(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments ORDER BY createdAt DESC")
    suspend fun getAllAttachments(): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE id = :id LIMIT 1")
    suspend fun getAttachmentById(id: Long): AttachmentEntity?

    @Query("UPDATE attachments SET pageTextsJson = :json WHERE id = :id")
    suspend fun updatePageTexts(id: Long, json: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachments(attachments: List<AttachmentEntity>)

    @Delete
    suspend fun deleteAttachment(attachment: AttachmentEntity)

    @Query("DELETE FROM attachments WHERE taskId = :taskId")
    suspend fun deleteForTask(taskId: Long)

    @Query("DELETE FROM attachments WHERE personId = :personId")
    suspend fun deleteForPerson(personId: Long)

    @Query("DELETE FROM attachments WHERE assetId = :assetId")
    suspend fun deleteForAsset(assetId: Long)

    @Query("DELETE FROM attachments WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: Long)

    @Query("DELETE FROM attachments")
    suspend fun deleteAllAttachments()
}
