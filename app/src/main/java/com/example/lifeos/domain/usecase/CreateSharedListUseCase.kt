package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.SharedListInviteCode
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListMembership
import com.example.lifeos.domain.repository.SharedListRepository
import javax.inject.Inject

class CreateSharedListUseCase @Inject constructor(
    private val sharedListRepository: SharedListRepository,
) {
    suspend operator fun invoke(
        displayName: String,
        nowEpochMs: Long = System.currentTimeMillis(),
        validityDays: Long = RenewSharedListInviteUseCase.DEFAULT_VALIDITY_DAYS,
    ): SharedList? {
        val name = displayName.trim()
        if (name.isEmpty()) return null
        var code = SharedListInviteCode.generate()
        var attempts = 0
        while (sharedListRepository.getSharedListByInviteCode(code) != null && attempts < 16) {
            code = SharedListInviteCode.generate()
            attempts++
        }
        if (sharedListRepository.getSharedListByInviteCode(code) != null) return null
        val id = sharedListRepository.insertSharedList(
            SharedList(
                displayName = name,
                inviteCode = code,
                membership = SharedListMembership.OWNER,
                inviteExpiresAtEpochMs = nowEpochMs + validityDays * DAY_MS,
            ),
        )
        return sharedListRepository.getSharedListById(id)
    }

    companion object {
        private const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
