package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.lifeos.data.local.entity.ProjectEntity
import com.example.lifeos.domain.model.ProjectStatus
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE isArchived = 0 ORDER BY title ASC")
    fun observeActiveProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY title ASC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY title ASC")
    suspend fun getAllProjects(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Long): ProjectEntity?

    @Query("SELECT * FROM projects WHERE categoryId = :categoryId AND isArchived = 0 ORDER BY title ASC")
    suspend fun getProjectsByCategoryId(categoryId: Long): List<ProjectEntity>

    @Insert
    suspend fun insertProject(project: ProjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjects(projects: List<ProjectEntity>)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query(
        """
        UPDATE projects
        SET title = :title, categoryId = :categoryId, status = :status, targetDate = :targetDate,
            notes = :notes, createdAt = :createdAt, isArchived = :isArchived
        WHERE id = :id
        """,
    )
    suspend fun updateProjectDetails(
        id: Long,
        title: String,
        categoryId: Long,
        status: ProjectStatus,
        targetDate: LocalDate?,
        notes: String?,
        createdAt: Long,
        isArchived: Boolean,
    )

    @Query("UPDATE projects SET isArchived = :archived WHERE id = :id")
    suspend fun updateArchived(id: Long, archived: Boolean)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()
}
