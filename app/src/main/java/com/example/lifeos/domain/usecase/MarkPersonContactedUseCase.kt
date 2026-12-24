package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonContact
import com.example.lifeos.domain.repository.PersonRepository
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class MarkPersonContactedUseCase @Inject constructor(
    private val personRepository: PersonRepository,
) {
    suspend operator fun invoke(
        personId: Long,
        on: LocalDate = LocalDate.now(),
        note: String = "",
    ): Person? = updateHistory(personId) { history ->
        val trimmed = note.trim()
        if (trimmed.isEmpty() && history.any { it.date == on && it.note.isEmpty() }) {
            history
        } else {
            history + PersonContact(UUID.randomUUID().toString(), on, trimmed)
        }
    }

    suspend fun undo(personId: Long, contactId: String): Person? =
        updateHistory(personId) { history -> history.filterNot { it.id == contactId } }

    private suspend fun updateHistory(
        personId: Long,
        change: (List<PersonContact>) -> List<PersonContact>,
    ): Person? = personRepository.withPersonTransaction {
        val person = personRepository.getPersonById(personId) ?: return@withPersonTransaction null
        if (person.isArchived) return@withPersonTransaction person
        val updated = person.copy(contactHistory = change(person.contactHistory))
        if (updated != person) personRepository.updatePerson(updated)
        updated
    }
}
