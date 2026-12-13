package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListMembership
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class JoinSharedListByInviteCodeUseCaseTest {

    @Test
    fun createsListWhenCodeIsNew() = runBlocking {
        val repo = FakeSharedListRepository()
        val useCase = JoinSharedListByInviteCodeUseCase(repo)

        val joined = useCase("abcd-2345", "Market")

        assertNotNull(joined)
        assertEquals("ABCD2345", joined!!.inviteCode)
        assertEquals("Market", joined.displayName)
        assertEquals(SharedListMembership.MEMBER, joined.membership)
    }

    @Test
    fun returnsExistingListForSameCode() = runBlocking {
        val repo = FakeSharedListRepository()
        repo.insertSharedList(SharedList(displayName = "Ev", inviteCode = "HJKL6789"))
        val useCase = JoinSharedListByInviteCodeUseCase(repo)

        val joined = useCase("hjkl6789", "Diğer ad")

        assertNotNull(joined)
        assertEquals("Ev", joined!!.displayName)
        assertEquals(1, repo.getAllSharedLists().size)
    }

    @Test
    fun rejectsExpiredInvite() = runBlocking {
        val repo = FakeSharedListRepository()
        repo.insertSharedList(
            SharedList(
                displayName = "Ev",
                inviteCode = "HJKL6789",
                inviteExpiresAtEpochMs = 10L,
            ),
        )
        val useCase = JoinSharedListByInviteCodeUseCase(repo)
        assertNull(useCase("hjkl6789", nowEpochMs = 11L))
    }

    @Test
    fun rejectsInvalidCode() = runBlocking {
        val useCase = JoinSharedListByInviteCodeUseCase(FakeSharedListRepository())
        assertNull(useCase("bad"))
    }
}
