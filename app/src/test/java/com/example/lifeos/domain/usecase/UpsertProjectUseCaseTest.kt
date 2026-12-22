package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.repository.ProjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UpsertProjectUseCaseTest {

    @Test
    fun insert_trimsTitleAndAssignsId() = runBlocking {
        val repo = FakeProjectRepository()
        val useCase = UpsertProjectUseCase(repo)

        val saved = useCase(
            UpsertProjectParams(
                title = "  Yeni proje  ",
                categoryId = 2L,
                status = ProjectStatus.ACTIVE,
                targetDate = LocalDate.of(2026, 4, 1),
                notes = "  not  ",
                createdAt = 100L,
            ),
        )

        assertTrue(saved.id > 0L)
        assertEquals("Yeni proje", saved.title)
        assertEquals("not", saved.notes)
        assertEquals(2L, saved.categoryId)
        assertEquals(LocalDate.of(2026, 4, 1), saved.targetDate)
    }

    @Test
    fun update_keepsExistingId() = runBlocking {
        val repo = FakeProjectRepository()
        val id = repo.insertProject(
            Project(title = "Eski", categoryId = 1L, createdAt = 1L),
        )
        val useCase = UpsertProjectUseCase(repo)

        val updated = useCase(
            UpsertProjectParams(
                existingId = id,
                title = "Güncel",
                categoryId = 3L,
                createdAt = 1L,
            ),
        )

        assertEquals(id, updated.id)
        assertEquals("Güncel", updated.title)
        assertEquals(3L, repo.getProjectById(id)?.categoryId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankTitle_throws() = runBlocking {
        UpsertProjectUseCase(FakeProjectRepository())(
            UpsertProjectParams(title = "   ", categoryId = 1L),
        )
        Unit
    }

    internal class FakeProjectRepository : ProjectRepository {
        private val projects = mutableListOf<Project>()
        private var nextId = 1L

        override fun observeActiveProjects(): Flow<List<Project>> =
            flowOf(projects.filterNot { it.isArchived })

        override fun observeAllProjects(): Flow<List<Project>> = flowOf(projects)
        override suspend fun getAllProjects(): List<Project> = projects.toList()
        override suspend fun getProjectById(id: Long): Project? = projects.find { it.id == id }
        override suspend fun getProjectsByCategoryId(categoryId: Long): List<Project> =
            projects.filter { it.categoryId == categoryId }

        override suspend fun insertProject(project: Project): Long {
            val id = if (project.id == 0L) nextId++ else project.id
            projects.removeAll { it.id == id }
            projects += project.copy(id = id)
            return id
        }

        override suspend fun updateProject(project: Project) {
            projects.removeAll { it.id == project.id }
            projects += project
        }

        override suspend fun archiveProject(id: Long, archived: Boolean) {
            val index = projects.indexOfFirst { it.id == id }
            if (index >= 0) projects[index] = projects[index].copy(isArchived = archived)
        }

        override suspend fun deleteProject(project: Project) {
            projects.removeAll { it.id == project.id }
        }

        override suspend fun replaceAllProjects(projects: List<Project>) {
            this.projects.clear()
            this.projects += projects
        }
    }
}
