package com.example.lifeos.ui.catalog

import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.ui.TaskUserMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogWritesTest {

    @Test
    fun joinSharedList_reportsSuccessWhenListReturned() {
        val (message, contactsEffect) = CatalogWriteOutcomes.joinSharedList(
            SharedList(id = 1, displayName = "Market", inviteCode = "ABCD2345"),
        )

        assertEquals(TaskUserMessage.SharedListJoined, message)
        assertNull(contactsEffect)
    }

    @Test
    fun joinSharedList_reportsFailureWhenListMissing() {
        val (message, contactsEffect) = CatalogWriteOutcomes.joinSharedList(null)

        assertEquals(TaskUserMessage.SharedListJoinFailed, message)
        assertNull(contactsEffect)
    }

    @Test
    fun mergePeople_keepsCandidatesWhenMergeFails() {
        val (message, contactsEffect) = CatalogWriteOutcomes.mergePeople(
            merged = null,
            keepId = 1L,
            discardId = 2L,
        )

        assertEquals(TaskUserMessage.ContactsImportFailed, message)
        assertNull(contactsEffect)
    }

    @Test
    fun mergePeople_removesCandidatesOnlyAfterSuccessfulMerge() {
        val (message, contactsEffect) = CatalogWriteOutcomes.mergePeople(
            merged = Person(id = 1, displayName = "Ali"),
            keepId = 1L,
            discardId = 2L,
        )

        assertEquals(TaskUserMessage.PeopleMerged, message)
        val (personIds) = contactsEffect as CatalogContactsEffect.RemoveMergeIds
        assertEquals(setOf(1L, 2L), personIds)
    }
}
