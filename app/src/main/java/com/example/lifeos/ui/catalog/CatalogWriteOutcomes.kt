package com.example.lifeos.ui.catalog

import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.ui.TaskUserMessage

/** Katalog yazma sonuçlarının saf eşlemesi — unit test için bağımlılıksız. */
internal object CatalogWriteOutcomes {
    fun joinSharedList(joined: SharedList?): CatalogWriteOutcome =
        CatalogWriteOutcome(
            message = if (joined != null) {
                TaskUserMessage.SharedListJoined
            } else {
                TaskUserMessage.SharedListJoinFailed
            },
        )

    fun mergePeople(
        merged: Person?,
        keepId: Long,
        discardId: Long,
    ): CatalogWriteOutcome {
        if (merged == null) {
            return CatalogWriteOutcome(message = TaskUserMessage.ContactsImportFailed)
        }
        return CatalogWriteOutcome(
            message = TaskUserMessage.PeopleMerged,
            contactsEffect = CatalogContactsEffect.RemoveMergeIds(
                personIds = setOf(keepId, discardId),
            ),
        )
    }
}
