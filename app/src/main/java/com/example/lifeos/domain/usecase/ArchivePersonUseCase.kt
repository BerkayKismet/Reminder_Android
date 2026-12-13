package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Kişiyi soft arşivler ve bağlı görevlerde [personId] bağını koparır (FK null).
 */
class ArchivePersonUseCase @Inject constructor(
    private val personRepository: PersonRepository,
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(personId: Long): Boolean {
        val person = personRepository.getPersonById(personId) ?: return false
        if (person.isArchived) return true
        taskRepository.clearPersonLinks(personId)
        personRepository.archivePerson(personId, archived = true)
        return true
    }
}
