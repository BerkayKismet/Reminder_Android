package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.contacts.ContactsGateway
import com.example.lifeos.domain.contacts.DeviceContact
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.repository.PersonRepository
import java.util.UUID
import javax.inject.Inject

data class ContactsImportResult(
    val batchId: String,
    val importedCount: Int,
    val skippedExistingLookup: Int,
    val mergeCandidates: List<ContactsMergeCandidate>,
)

data class ContactsMergeCandidate(
    val importedPersonId: Long,
    val existingPersonId: Long,
    val displayName: String,
)

/**
 * Cihaz rehberinden `people` içe aktarır. Aynı [Person.contactsLookupKey] atlanır.
 * Aynı görünen ad için birleştirme adayı döner (UI karar verir). Geri alma: [UndoContactsImportUseCase].
 */
class ImportContactsUseCase @Inject constructor(
    private val contactsGateway: ContactsGateway,
    private val personRepository: PersonRepository,
) {
    suspend operator fun invoke(): ContactsImportResult? {
        if (!contactsGateway.hasPermission()) return null
        val contacts = contactsGateway.listContacts()
        if (contacts.isEmpty()) {
            return ContactsImportResult(
                batchId = "",
                importedCount = 0,
                skippedExistingLookup = 0,
                mergeCandidates = emptyList(),
            )
        }
        val batchId = UUID.randomUUID().toString()
        val existing = personRepository.getAllPeople()
        val byLookup = existing
            .mapNotNull { person -> person.contactsLookupKey?.let { it to person } }
            .toMap()
        val activeByName = existing
            .filter { !it.isArchived }
            .groupBy { it.displayName.trim().lowercase() }

        var imported = 0
        var skipped = 0
        val merges = mutableListOf<ContactsMergeCandidate>()

        for (contact in contacts) {
            val key = contact.lookupKey.trim()
            if (key.isEmpty() || contact.displayName.isBlank()) continue
            if (byLookup.containsKey(key)) {
                skipped++
                continue
            }
            val person = contact.toPerson(batchId)
            val id = personRepository.insertPerson(person)
            imported++
            val nameKey = person.displayName.trim().lowercase()
            val nameMatches = activeByName[nameKey].orEmpty()
                .filter { it.contactsLookupKey == null || it.contactsLookupKey != key }
            nameMatches.firstOrNull()?.let { existingPerson ->
                merges += ContactsMergeCandidate(
                    importedPersonId = id,
                    existingPersonId = existingPerson.id,
                    displayName = person.displayName,
                )
            }
        }

        return ContactsImportResult(
            batchId = batchId,
            importedCount = imported,
            skippedExistingLookup = skipped,
            mergeCandidates = merges,
        )
    }

    private fun DeviceContact.toPerson(batchId: String): Person = Person(
        displayName = displayName.trim(),
        birthday = birthday,
        notes = note?.trim()?.takeIf { it.isNotEmpty() },
        contactsLookupKey = lookupKey.trim(),
        importBatchId = batchId,
    )
}
