package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.SharedListInviteCode
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.repository.SharedListRepository
import javax.inject.Inject

/**
 * Geçerli daveti bu cihazdaki liste kaydıyla doğrular.
 */
class JoinSharedListByInviteCodeUseCase @Inject constructor(
    private val sharedListRepository: SharedListRepository,
) {
    suspend operator fun invoke(
        inviteCodeRaw: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): SharedList? {
        val code = SharedListInviteCode.normalize(inviteCodeRaw) ?: return null
        val existing = sharedListRepository.getSharedListByInviteCode(code) ?: return null
        if (existing.sharingPaused || existing.isInviteExpired(nowEpochMs)) return null
        if (existing.isArchived) {
            sharedListRepository.archiveSharedList(existing.id, archived = false)
            return existing.copy(isArchived = false)
        }
        return existing
    }
}
