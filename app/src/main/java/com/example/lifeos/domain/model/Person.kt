package com.example.lifeos.domain.model

import java.time.LocalDate

/**
 * İlişki kartı (CRM değil). Zamanlı taahhütlere opsiyonel bağlanır.
 * [contactsLookupKey] / [importBatchId]: rehber import (Faz N); geri alınabilir.
 */
data class Person(
    val id: Long = 0,
    val displayName: String,
    val relationLabel: String? = null,
    val birthday: LocalDate? = null,
    val notes: String? = null,
    val lastContactAt: LocalDate? = null,
    val preferredContactEveryDays: Int? = null,
    val contactsLookupKey: String? = null,
    val importBatchId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
    val specialDays: List<PersonSpecialDay> = emptyList(),
    val privateGiftIdeas: List<PrivateGiftIdea> = emptyList(),
    val contactHistory: List<PersonContact> = emptyList(),
) {
    val latestContactDate: LocalDate?
        get() = listOfNotNull(lastContactAt, contactHistory.maxOfOrNull(PersonContact::date)).maxOrNull()
}
