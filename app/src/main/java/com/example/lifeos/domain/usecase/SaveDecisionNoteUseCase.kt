package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.DecisionNote
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class SaveDecisionNoteRequest(
    val sourceId: Long?,
    val projectId: Long?,
    val title: String,
    val expected: DecisionNote?,
    val note: DecisionNote,
    val selectedDecisionIds: Set<String>,
    val reviewTitle: String,
    val creationId: String? = null,
)

data class SaveDecisionNoteResult(
    val source: Task,
    val reviewToSchedule: Task? = null,
    val reviewToCancel: Long? = null,
)

class DecisionNoteConflict : IllegalStateException()

class SaveDecisionNoteUseCase @Inject constructor(
    private val tasks: TaskRepository,
    private val projects: ProjectRepository,
) {
    suspend operator fun invoke(
        request: SaveDecisionNoteRequest,
        today: LocalDate,
        reviewTime: LocalTime,
    ): SaveDecisionNoteResult = tasks.withTaskTransaction {
        if (request.sourceId == null && request.projectId != null && request.creationId != null) {
            val alreadySaved = tasks.getTasksByProjectId(request.projectId)
                .firstOrNull { it.decisionNote?.creationId == request.creationId }
            if (alreadySaved != null) return@withTaskTransaction SaveDecisionNoteResult(alreadySaved)
        }
        val source = loadSource(request)
        val previous = source.decisionNote
        if (previous != request.expected) throw DecisionNoteConflict()
        val entries = request.note.decisions
        require(entries.all { it.id.isNotBlank() && it.text.isNotBlank() })
        require(entries.map { it.id }.distinct().size == entries.size)
        require(request.selectedDecisionIds.all { selected -> entries.any { it.id == selected } })
        val priorEntries = previous?.decisions.orEmpty().associateBy { it.id }
        val decisions = entries.map { entry ->
            val priorTaskId = priorEntries[entry.id]?.taskId
            val taskId = priorTaskId ?: if (entry.id in request.selectedDecisionIds) {
                tasks.insertTask(
                    linkedTask(source, title = entry.text.trim())
                        .copy(description = entry.responsible.trim()),
                ).id
            } else {
                null
            }
            entry.copy(text = entry.text.trim(), responsible = entry.responsible.trim(), taskId = taskId)
        }

        val reviewDate = request.note.reviewDate
        require(source.kind == LifeItemKind.NOTE || reviewDate == null)
        require(reviewDate == null || reviewDate >= today || reviewDate == previous?.reviewDate)
        val existingReview = previous?.reviewTaskId?.let { tasks.getTaskById(it) }
            ?.takeIf { it.decisionSourceId == source.id && !it.isInTrash && !it.isArchived && !it.isSkipped }
        val pendingReview = existingReview?.takeUnless { it.isCompleted }
        val reviewToCancel = pendingReview?.id?.takeIf { reviewDate == null }
        if (reviewToCancel != null) tasks.deleteTask(checkNotNull(pendingReview))

        val review = if (reviewDate != null &&
            (reviewDate != previous?.reviewDate || (existingReview == null && reviewDate >= today))
        ) {
            require(reviewDate >= today)
            val updated = (pendingReview ?: linkedTask(source, title = request.reviewTitle)).copy(
                date = reviewDate,
                notificationTime = reviewTime,
                hasNotification = true,
                isCompleted = false,
                manualOrder = tasks.nextManualOrder(reviewDate),
            )
            if (pendingReview == null) tasks.insertTask(updated) else {
                tasks.updateTask(updated)
                updated
            }
        } else {
            null
        }

        val saved = source.copy(
            decisionNote = request.note.copy(
                agenda = request.note.agenda.trim(),
                options = request.note.options.trim(),
                rationale = request.note.rationale.trim(),
                decisions = decisions,
                creationId = if (request.sourceId == null) request.creationId else previous?.creationId,
                reviewTaskId = if (reviewDate == null) null else review?.id ?: existingReview?.id,
            ),
        )
        tasks.updateTask(saved)
        SaveDecisionNoteResult(saved, review, reviewToCancel)
    }

    private suspend fun loadSource(request: SaveDecisionNoteRequest): Task {
        val sourceId = request.sourceId
        if (sourceId != null) {
            val task = tasks.getTaskById(sourceId) ?: throw DecisionNoteConflict()
            if (task.isInTrash || task.isArchived || task.isSkipped ||
                task.kind !in setOf(LifeItemKind.NOTE, LifeItemKind.EVENT)
            ) throw DecisionNoteConflict()
            return task
        }
        val project = request.projectId?.let { projects.getProjectById(it) }
            ?.takeUnless { it.isArchived } ?: throw DecisionNoteConflict()
        val title = request.title.trim()
        require(title.isNotEmpty())
        return tasks.insertTask(
            Task(
                title = title,
                categoryId = project.categoryId,
                projectId = project.id,
                kind = LifeItemKind.NOTE,
                hasNotification = false,
                manualOrder = tasks.nextManualOrder(null),
            ),
        )
    }

    private suspend fun linkedTask(source: Task, title: String): Task = Task(
        title = title,
        categoryId = source.categoryId,
        projectId = source.projectId,
        isPrivate = source.isPrivate,
        hasNotification = false,
        manualOrder = tasks.nextManualOrder(null),
        decisionSourceId = source.id,
    )
}
