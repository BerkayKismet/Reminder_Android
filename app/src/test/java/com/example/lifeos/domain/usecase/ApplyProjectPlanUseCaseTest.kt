package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectMilestone
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.prerequisiteIds
import com.example.lifeos.domain.previewMilestone
import com.example.lifeos.domain.previewProjectTemplate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ApplyProjectPlanUseCaseTest {
    private val date = LocalDate.of(2026, 3, 10)
    private val projects = UpsertProjectUseCaseTest.FakeProjectRepository()
    private val tasks = FakeTaskRepository()
    private val apply = ApplyProjectPlanUseCase(projects, tasks)

    @Test
    fun milestonePreviewShiftsOnlyPreviouslyLinkedOpenTasksAndAppliesAfterConfirmation() = runBlocking {
        val project = project()
        val pending = tasks.insertTask(task(project).copy(deadlineDate = date.plusDays(1)))
        val done = tasks.insertTask(task(project).copy(isCompleted = true))
        val added = tasks.insertTask(task(project))
        val milestone = ProjectMilestone("m", "Ara teslim", date, listOf(pending.id, done.id))
        val source = project.copy(milestones = listOf(milestone))
        projects.updateProject(source)
        val draft = milestone.copy(date = date.plusDays(3), taskIds = milestone.taskIds + added.id)

        val preview = previewMilestone(source, tasks.getTasksByProjectId(project.id), draft)

        assertEquals(listOf(pending.id), preview.changes.map { it.before.id })
        assertEquals(date, tasks.getTaskById(pending.id)?.date)
        val changed = apply.saveMilestone(preview).single()

        assertEquals(date.plusDays(3), changed.date)
        assertEquals(date.plusDays(4), changed.deadlineDate)
        assertEquals(date, tasks.getTaskById(done.id)?.date)
        assertEquals(date, tasks.getTaskById(added.id)?.date)
        assertEquals(listOf(draft), projects.getProjectById(project.id)?.milestones)
    }

    @Test
    fun staleMilestonePreviewLeavesDatesUntouchedAndCanBeRebuilt() = runBlocking {
        val project = project()
        val task = tasks.insertTask(task(project))
        val milestone = ProjectMilestone("m", "Ara teslim", date, listOf(task.id))
        val source = project.copy(milestones = listOf(milestone))
        projects.updateProject(source)
        val draft = milestone.copy(date = date.plusDays(2))
        val preview = previewMilestone(source, listOf(task), draft)
        val edited = task.copy(date = date.plusDays(4))
        tasks.updateTask(edited)

        assertTrue(runCatching { apply.saveMilestone(preview) }.exceptionOrNull() is ProjectPlanChangedException)
        assertEquals(edited, tasks.getTaskById(task.id))
        assertEquals(source, projects.getProjectById(source.id))

        val refreshed = previewMilestone(source, listOf(edited), draft)
        assertEquals(date.plusDays(6), apply.saveMilestone(refreshed).single().date)
    }

    @Test
    fun templateShiftsDatesAndRecreatesInternalLinksWithFreshUncheckedRecords() = runBlocking {
        val project = project().copy(targetDate = date.plusDays(10), notes = "Kişisel proje notu")
        val first = tasks.insertTask(task(project).copy(title = "İlk", isCompleted = true))
        val second = tasks.insertTask(task(project).copy(title = "İkinci", date = date.plusDays(1)))
        val privateTask = tasks.insertTask(task(project).copy(title = "Özel", isPrivate = true))
        val third = tasks.insertTask(
            task(project).copy(
                title = "Teslim",
                date = null,
                deadlineDate = date.plusDays(7),
                blockedByTaskId = first.id,
                additionalPrerequisiteIds = listOf(second.id, privateTask.id, 999L),
                personId = 8L,
                description = "Kişisel açıklama",
                subtasks = listOf(SubTask("old", "Kontrol", true)),
                isCompleted = true,
            ),
        )
        val milestone = ProjectMilestone("m", "Ara teslim", date.plusDays(5), listOf(third.id))
        val source = project.copy(milestones = listOf(milestone))
        projects.updateProject(source)
        val start = date.plusMonths(1)
        val preview = previewProjectTemplate(source, tasks.getTasksByProjectId(source.id), "Yeni", start)

        assertEquals(1, projects.getAllProjects().size)
        assertEquals(listOf(first.id, second.id), preview.tasks.last().prerequisiteIds)
        val newId = apply.createFromTemplate(preview)
        val copy = requireNotNull(projects.getProjectById(newId))
        val copiedTasks = tasks.getTasksByProjectId(newId).associateBy(Task::title)
        val delivery = copiedTasks.getValue("Teslim")

        assertEquals(setOf("İlk", "İkinci", "Teslim"), copiedTasks.keys)
        assertEquals(start, copiedTasks.getValue("İlk").date)
        assertEquals(start.plusDays(1), copiedTasks.getValue("İkinci").date)
        assertEquals(start.plusDays(7), delivery.deadlineDate)
        assertEquals(start.plusDays(10), copy.targetDate)
        assertEquals(start.plusDays(5), copy.milestones.single().date)
        assertEquals(listOf(delivery.id), copy.milestones.single().taskIds)
        assertEquals(listOf(copiedTasks.getValue("İlk").id, copiedTasks.getValue("İkinci").id), delivery.prerequisiteIds)
        assertNull(delivery.date)
        assertNull(delivery.personId)
        assertNull(copy.notes)
        assertEquals("", delivery.description)
        assertFalse(delivery.isCompleted)
        assertFalse(delivery.hasNotification)
        assertFalse(delivery.subtasks.single().isCompleted)
        assertNotEquals(third.subtasks.single().id, delivery.subtasks.single().id)
        assertEquals(third, tasks.getTaskById(third.id))
    }

    private suspend fun project(): Project {
        val draft = Project(title = "Kaynak", categoryId = 1L)
        return draft.copy(id = projects.insertProject(draft))
    }

    private fun task(project: Project) = Task(
        title = "Görev", date = date, categoryId = project.categoryId, projectId = project.id,
    )
}
