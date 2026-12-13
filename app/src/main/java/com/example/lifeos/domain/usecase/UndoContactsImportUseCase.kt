package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Son rehber içe aktarma partisini siler (geri alınabilir import).
 * Görev bağları null’lanır; elle düzenlenen alanlar da partideyse silinir.
 */
class UndoContactsImportUseCase @Inject constructor(
    private val personRepository: PersonRepository,
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(batchId: String): Int {
        val id = batchId.trim()
        if (id.isEmpty()) return 0
        val toRemove = personRepository.getPeopleByImportBatchId(id)
        toRemove.forEach { person ->
            taskRepository.clearPersonLinks(person.id)
            personRepository.deletePerson(person)
        }
        return toRemove.size
    }
}
