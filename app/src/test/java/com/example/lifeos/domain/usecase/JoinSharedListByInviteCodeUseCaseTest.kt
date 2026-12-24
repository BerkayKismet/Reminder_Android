package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.model.SharedList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class JoinSharedListByInviteCodeUseCaseTest {

    @Test
    fun rejectsUnknownCodeWithoutCreatingAList() = runBlocking {
        val repo = FakeSharedListRepository()
        val useCase = JoinSharedListByInviteCodeUseCase(repo)

        assertNull(useCase("abcd-2345"))
        assertEquals(emptyList<SharedList>(), repo.getAllSharedLists())
    }

    @Test
    fun rejectsPausedInviteEvenIfItsExpiryIsMissing() = runBlocking {
        val repo = FakeSharedListRepository()
        repo.insertSharedList(SharedList(displayName = "Ev", inviteCode = "HJKL6789", sharingPaused = true))

        assertNull(JoinSharedListByInviteCodeUseCase(repo)("hjkl6789"))
    }

    @Test
    fun returnsExistingListForSameCode() = runBlocking {
        val repo = FakeSharedListRepository()
        repo.insertSharedList(SharedList(displayName = "Ev", inviteCode = "HJKL6789"))
        val useCase = JoinSharedListByInviteCodeUseCase(repo)

        val joined = useCase("hjkl6789")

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
