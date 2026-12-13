package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeSharedListRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateSharedListUseCaseTest {

    @Test
    fun createsListWithInviteCode() = runBlocking {
        val repo = FakeSharedListRepository()
        val useCase = CreateSharedListUseCase(repo)

        val created = useCase("  Market  ")

        assertNotNull(created)
        assertEquals("Market", created!!.displayName)
        assertTrue(created.inviteCode.isNotBlank())
        assertEquals(1, repo.getAllSharedLists().size)
    }

    @Test
    fun blankName_returnsNull() = runBlocking {
        val useCase = CreateSharedListUseCase(FakeSharedListRepository())
        assertNull(useCase("   "))
    }
}
