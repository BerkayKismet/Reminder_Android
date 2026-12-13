package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.repository.PersonRepository
import java.time.LocalDate
import javax.inject.Inject

/** Son iletişim tarihini bugüne çeker. */
class MarkPersonContactedUseCase @Inject constructor(
    private val personRepository: PersonRepository,
) {
    suspend operator fun invoke(
        personId: Long,
        on: LocalDate = LocalDate.now(),
    ): Person? {
        val person = personRepository.getPersonById(personId) ?: return null
        if (person.isArchived) return person
        val updated = person.copy(lastContactAt = on)
        personRepository.updatePerson(updated)
        return updated
    }
}
