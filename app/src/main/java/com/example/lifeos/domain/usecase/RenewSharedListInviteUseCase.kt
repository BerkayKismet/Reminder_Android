package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.SharedListInviteCode
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListMembership
import com.example.lifeos.domain.repository.SharedListRepository
import javax.inject.Inject

/**
 * Sahip için davet kodunu yeniler ve süreyi uzatır (varsayılan 7 gün).
 */
class RenewSharedListInviteUseCase @Inject constructor(
    private val sharedListRepository: SharedListRepository,
) {
    suspend operator fun invoke(
        sharedListId: Long,
        validityDays: Long = DEFAULT_VALIDITY_DAYS,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): SharedList? {
        val list = sharedListRepository.getSharedListById(sharedListId) ?: return null
        if (list.membership != SharedListMembership.OWNER) return null
        if (list.isArchived) return null

        var code = SharedListInviteCode.generate()
        var attempts = 0
        while (
            sharedListRepository.getSharedListByInviteCode(code)?.id != list.id &&
            sharedListRepository.getSharedListByInviteCode(code) != null &&
            attempts < 16
        ) {
            code = SharedListInviteCode.generate()
            attempts++
        }
        if (
            sharedListRepository.getSharedListByInviteCode(code) != null &&
            sharedListRepository.getSharedListByInviteCode(code)?.id != list.id
        ) {
            return null
        }

        val updated = list.copy(
            inviteCode = code,
            inviteExpiresAtEpochMs = nowEpochMs + validityDays * DAY_MS,
        )
        sharedListRepository.updateSharedList(updated)
        return sharedListRepository.getSharedListById(sharedListId)
    }

    companion object {
        const val DEFAULT_VALIDITY_DAYS = 7L
        private const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
