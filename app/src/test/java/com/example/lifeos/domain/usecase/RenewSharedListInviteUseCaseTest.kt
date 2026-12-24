package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeSharedListRepository
import com.example.lifeos.domain.SharedListInviteCode
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListMembership
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RenewSharedListInviteUseCaseTest {

    @Test
    fun `sahip davet kodunu ve sureyi yeniler`() = runBlocking {
        val repo = FakeSharedListRepository()
        val id = repo.insertSharedList(
            SharedList(
                displayName = "Ev",
                inviteCode = "ABCD2345",
                membership = SharedListMembership.OWNER,
                inviteExpiresAtEpochMs = 1L,
            ),
        )
        val now = 1_000_000L
        val renewed = RenewSharedListInviteUseCase(repo)(id, validityDays = 7, nowEpochMs = now)!!
        assertNotEquals("ABCD2345", renewed.inviteCode)
        assertEquals(SharedListInviteCode.LENGTH, renewed.inviteCode.length)
        assertEquals(now + 7L * 24 * 60 * 60 * 1000, renewed.inviteExpiresAtEpochMs)
    }

    @Test
    fun pausedSharingCannotBeResumedByRenewingTheInvite() = runBlocking {
        val repo = FakeSharedListRepository()
        val list = SharedList(displayName = "Ev", inviteCode = "ABCD2345", sharingPaused = true)
        val id = repo.insertSharedList(list)

        assertNull(RenewSharedListInviteUseCase(repo)(id))
        assertEquals(list.copy(id = id), repo.getSharedListById(id))
    }

    @Test
    fun `uye daveti yenileyemez`() = runBlocking {
        val repo = FakeSharedListRepository()
        val id = repo.insertSharedList(
            SharedList(
                displayName = "Ev",
                inviteCode = "ABCD2345",
                membership = SharedListMembership.MEMBER,
            ),
        )
        assertNull(RenewSharedListInviteUseCase(repo)(id))
        assertNotNull(repo.getSharedListById(id))
    }
}
