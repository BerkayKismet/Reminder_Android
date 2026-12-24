package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.annualSpecialDays
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * İki kişiyi birleştirir: [keepId] kalır, [discardId] silinir; görev bağları keep’e taşınır.
 * Contacts lookup / import batch keep üzerinde korunur (discard’tan doluysa kopyalanır).
 */
class MergePeopleUseCase @Inject constructor(
    private val personRepository: PersonRepository,
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(keepId: Long, discardId: Long): Person? = personRepository.withPersonTransaction {
        if (keepId == discardId) return@withPersonTransaction personRepository.getPersonById(keepId)
        val keep = personRepository.getPersonById(keepId) ?: return@withPersonTransaction null
        val discard = personRepository.getPersonById(discardId) ?: return@withPersonTransaction keep

        taskRepository.reassignPersonLinks(fromPersonId = discardId, toPersonId = keepId)

        val merged = keep.copy(
            displayName = keep.displayName.ifBlank { discard.displayName },
            relationLabel = keep.relationLabel ?: discard.relationLabel,
            birthday = keep.birthday ?: discard.birthday,
            specialDays = (keep.annualSpecialDays() + discard.annualSpecialDays()).distinctBy {
                Triple(it.kind, it.monthDay, it.label)
            },
            privateGiftIdeas = (keep.privateGiftIdeas + discard.privateGiftIdeas).distinct(),
            notes = listOfNotNull(keep.notes, discard.notes)
                .distinct()
                .joinToString("\n")
                .takeIf { it.isNotBlank() },
            lastContactAt = listOfNotNull(keep.lastContactAt, discard.lastContactAt).maxOrNull(),
            contactHistory = (keep.contactHistory + discard.contactHistory).distinctBy { it.id },
            preferredContactEveryDays = keep.preferredContactEveryDays
                ?: discard.preferredContactEveryDays,
            contactsLookupKey = keep.contactsLookupKey ?: discard.contactsLookupKey,
            importBatchId = keep.importBatchId ?: discard.importBatchId,
        )
        personRepository.updatePerson(merged)
        personRepository.deletePerson(discard)
        return@withPersonTransaction personRepository.getPersonById(keepId)
    }
}
