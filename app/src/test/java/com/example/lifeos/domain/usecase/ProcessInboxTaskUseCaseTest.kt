package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessInboxTaskUseCaseTest {
    private val tasks = FakeTaskRepository()
    private val projects = UpsertProjectUseCaseTest.FakeProjectRepository()
    private val people = FakePersonRepository()
    private val process = ProcessInboxTaskUseCase(tasks, projects, people)
    private val date = LocalDate.of(2026, 12, 23)

    @Test
    fun planningUpdatesSameRecordAndRetryDoesNotDuplicateIt() = runBlocking {
        val task = tasks.insertTask(Task(title = "Draft", categoryId = 1, deadlineDate = date.plusDays(2)))
        val placement = InboxTaskPlacement.Plan(date)

        assertTrue(process(task, "Edited", "Details", placement))
        assertFalse(process(task, "Edited", "Details", placement))
        assertEquals(
            task.copy(
                title = "Edited",
                description = "Details",
                date = date,
                gtdStatus = GtdStatus.NEXT,
                hasNotification = false,
            ),
            tasks.getAllTasks().single(),
        )
    }

    @Test
    fun projectAndWaitingPlacementsLeaveOnlyUnprocessedTasksInOrder() = runBlocking {
        val later = tasks.insertTask(Task(title = "Later", categoryId = 1, createdAt = 3))
        val first = tasks.insertTask(Task(title = "First", categoryId = 1, createdAt = 1))
        val second = tasks.insertTask(Task(title = "Second", categoryId = 1, createdAt = 1))
        val project = projects.insertProject(Project(title = "Project", categoryId = 2))
        val person = people.insertPerson(Person(displayName = "Ada"))

        assertEquals(listOf(first, second, later), UndatedInboxRules.processingQueue(tasks.getUndatedInbox()))
        assertTrue(process(first, first.title, first.description, InboxTaskPlacement.Project(project)))
        assertTrue(process(second, second.title, second.description, InboxTaskPlacement.Waiting(person)))

        assertEquals(first.copy(projectId = project, gtdStatus = GtdStatus.NEXT), tasks.getTaskById(first.id))
        assertEquals(second.copy(personId = person, gtdStatus = GtdStatus.WAITING), tasks.getTaskById(second.id))
        assertEquals(listOf(later), UndatedInboxRules.processingQueue(tasks.getUndatedInbox()))
        assertEquals(3, tasks.getAllTasks().size)
    }

    @Test
    fun unavailableDestinationLeavesTaskPendingAndAcceptsRetryWithSameText() = runBlocking {
        val task = tasks.insertTask(Task(title = "Original", categoryId = 1))
        val archivedPerson = people.insertPerson(Person(displayName = "Ada", isArchived = true))

        assertFalse(process(task, "Edited", "Details", InboxTaskPlacement.Waiting(archivedPerson)))
        assertFalse(process(task, "Edited", "Details", InboxTaskPlacement.Project(99)))
        assertEquals(listOf(task), UndatedInboxRules.processingQueue(tasks.getUndatedInbox()))

        people.archivePerson(archivedPerson, false)
        assertTrue(process(task, "Edited", "Details", InboxTaskPlacement.Waiting(archivedPerson)))
        assertEquals(
            task.copy(title = "Edited", description = "Details", personId = archivedPerson, gtdStatus = GtdStatus.WAITING),
            tasks.getAllTasks().single(),
        )
    }

    @Test
    fun staleSnapshotDoesNotOverwriteConcurrentEdit() = runBlocking {
        val task = tasks.insertTask(Task(title = "Original", categoryId = 1))
        val changed = task.copy(title = "Changed elsewhere")
        tasks.updateTask(changed)

        assertFalse(process(task, "New title", "", InboxTaskPlacement.Plan(date)))
        assertEquals(changed, tasks.getAllTasks().single())
    }
}
