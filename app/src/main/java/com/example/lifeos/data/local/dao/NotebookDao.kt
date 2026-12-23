package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.lifeos.data.local.entity.NotebookEntity
import com.example.lifeos.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotebookDao {
    @Query("SELECT * FROM notebooks ORDER BY title COLLATE NOCASE, id")
    fun observeNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks ORDER BY id")
    suspend fun getNotebooks(): List<NotebookEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM notebooks WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    @Insert
    suspend fun insert(notebook: NotebookEntity)

    @Insert
    suspend fun insertAll(notebooks: List<NotebookEntity>)

    @Query("DELETE FROM notebooks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM notebooks")
    suspend fun deleteAll()

    @Query(
        """SELECT * FROM tasks WHERE kind = 'NOTE' AND deletedAt IS NULL
            ORDER BY isNotePinned DESC, createdAt DESC, id DESC""",
    )
    fun observeNotes(): Flow<List<TaskEntity>>

    @Query("UPDATE tasks SET notebookId = :notebookId WHERE id = :id AND kind = 'NOTE' AND deletedAt IS NULL")
    suspend fun moveNote(id: Long, notebookId: Long?): Int

    @Query("UPDATE tasks SET isNotePinned = :pinned WHERE id = :id AND kind = 'NOTE' AND deletedAt IS NULL")
    suspend fun setPinned(id: Long, pinned: Boolean): Int

    @Query("UPDATE tasks SET notebookId = :destinationId WHERE notebookId = :sourceId")
    suspend fun moveNotebookContents(sourceId: Long, destinationId: Long?)
}
