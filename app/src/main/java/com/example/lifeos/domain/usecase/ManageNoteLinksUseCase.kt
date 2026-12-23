package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.NoteLinkRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalTime
import javax.inject.Inject

class ManageNoteLinksUseCase @Inject constructor(
    private val tasks: TaskRepository,
    private val links: NoteLinkRepository,
    private val people: PersonRepository,
    private val assets: AssetRepository,
    private val projects: ProjectRepository,
    private val addTask: AddTaskUseCase,
) {
    suspend fun link(noteId: Long, kind: NoteLinkKind, targetId: Long) = tasks.withTaskTransaction {
        requireNote(noteId)
        require(noteId != targetId || kind !in setOf(NoteLinkKind.NOTE, NoteLinkKind.TASK))
        require(when (kind) {
            NoteLinkKind.PERSON -> people.getPersonById(targetId)?.isArchived == false
            NoteLinkKind.ASSET -> assets.getAssetById(targetId)?.isArchived == false
            NoteLinkKind.PROJECT -> projects.getProjectById(targetId)?.isArchived == false
            NoteLinkKind.NOTE -> isTaskOfKind(targetId, LifeItemKind.NOTE)
            NoteLinkKind.TASK -> isTaskOfKind(targetId, LifeItemKind.TASK)
        })
        links.add(NoteLink.between(noteId, kind, targetId))
    }

    suspend fun unlink(link: NoteLink) = links.remove(link)

    suspend fun convert(source: Task, selectedLines: Set<Int>, parentId: Long?) =
        tasks.withTaskTransaction {
            val note = requireNote(source.id)
            require(note.description == source.description)
            val lines = note.description.lines()
            require(selectedLines.isNotEmpty() && selectedLines.all { it in lines.indices })
            val titles = selectedLines.sorted().map { lines[it].trim() }
            require(titles.none(String::isBlank))
            if (parentId == null) {
                titles.forEach { title ->
                    val task = addTask(
                        AddTaskParams(
                            title = title,
                            description = "",
                            isRepeating = false,
                            repeatInterval = 0,
                            repeatType = RepeatType.NONE,
                            notificationTime = LocalTime.of(9, 0),
                            hasNotification = false,
                            remindBeforeOffsets = emptyList(),
                            categoryId = note.categoryId,
                            isPrivate = note.isPrivate,
                        ),
                    ).primary
                    links.add(NoteLink(note.id, NoteLinkKind.TASK, task.id))
                }
            } else {
                val parent = requireNotNull(tasks.getTaskById(parentId))
                require(canReceiveNoteSubtasks(note, parent))
                val subtasks = titles.map { SubTask(title = it) }
                tasks.updateTask(parent.copy(subtasks = parent.subtasks + subtasks))
                subtasks.forEach { links.add(NoteLink(note.id, NoteLinkKind.TASK, parent.id, it.id)) }
            }
        }

    private suspend fun isTaskOfKind(id: Long, kind: LifeItemKind): Boolean =
        tasks.getTaskById(id)?.let { !it.isInTrash && it.kind == kind } == true

    private suspend fun requireNote(id: Long): Task =
        requireNotNull(tasks.getTaskById(id)).also { require(!it.isInTrash && it.kind == LifeItemKind.NOTE) }
}

fun canReceiveNoteSubtasks(note: Task, parent: Task): Boolean =
    parent.kind == LifeItemKind.TASK && !parent.isInTrash && !parent.isArchived &&
        !parent.isCompleted && !parent.isRepeating && parent.sharedListId == null &&
        (!note.isPrivate || parent.isPrivate)
