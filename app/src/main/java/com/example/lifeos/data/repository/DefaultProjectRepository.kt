package com.example.lifeos.data.repository

import com.example.lifeos.data.local.dao.ProjectDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.repository.ProjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
) : ProjectRepository {

    override fun observeActiveProjects(): Flow<List<Project>> =
        projectDao.observeActiveProjects().map { entities -> entities.map { it.toDomain() } }

    override fun observeAllProjects(): Flow<List<Project>> =
        projectDao.observeAllProjects().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllProjects(): List<Project> =
        projectDao.getAllProjects().map { it.toDomain() }

    override suspend fun getProjectById(id: Long): Project? =
        projectDao.getProjectById(id)?.toDomain()

    override suspend fun getProjectsByCategoryId(categoryId: Long): List<Project> =
        projectDao.getProjectsByCategoryId(categoryId).map { it.toDomain() }

    override suspend fun insertProject(project: Project): Long =
        projectDao.insertProject(project.toEntity())

    override suspend fun updateProject(project: Project) =
        projectDao.updateProject(project.toEntity())

    override suspend fun updateProjectDetails(project: Project) = project.toEntity().let {
        projectDao.updateProjectDetails(
            it.id, it.title, it.categoryId, it.status, it.targetDate,
            it.notes, it.createdAt, it.isArchived,
        )
    }

    override suspend fun archiveProject(id: Long, archived: Boolean) =
        projectDao.updateArchived(id, archived)

    override suspend fun deleteProject(project: Project) =
        projectDao.deleteProject(project.toEntity())

    override suspend fun replaceAllProjects(projects: List<Project>) {
        projectDao.deleteAllProjects()
        if (projects.isNotEmpty()) {
            projectDao.insertProjects(projects.map { it.toEntity() })
        }
    }
}
