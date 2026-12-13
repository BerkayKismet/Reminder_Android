package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.LifeLinkRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Göreve kişi bağlar veya bağı kaldırır. Kind / arşiv kurallarına uyar.
 */
class LinkTaskPersonUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val personRepository: PersonRepository,
) {
    suspend operator fun invoke(taskId: Long, personId: Long?): Task? {
        val task = taskRepository.getTaskById(taskId) ?: return null
        val personArchived = personId?.let { id ->
            personRepository.getPersonById(id)?.isArchived == true
        } ?: false
        val resolved = LifeLinkRules.resolvePersonId(
            kind = task.kind,
            personId = personId,
            personArchived = personArchived,
        )
        if (task.personId == resolved) return task
        val updated = task.copy(personId = resolved)
        taskRepository.updateTask(updated)
        return updated
    }
}
