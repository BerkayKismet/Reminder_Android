package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.Project
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
    fun observeActiveProjects(): Flow<List<Project>>
    fun observeAllProjects(): Flow<List<Project>>
    suspend fun getAllProjects(): List<Project>
    suspend fun getProjectById(id: Long): Project?
    suspend fun getProjectsByCategoryId(categoryId: Long): List<Project>
    suspend fun insertProject(project: Project): Long
    suspend fun updateProject(project: Project)
    suspend fun updateProjectDetails(project: Project) = updateProject(project)
    suspend fun archiveProject(id: Long, archived: Boolean = true)
    suspend fun deleteProject(project: Project)
    suspend fun replaceAllProjects(projects: List<Project>)
}
