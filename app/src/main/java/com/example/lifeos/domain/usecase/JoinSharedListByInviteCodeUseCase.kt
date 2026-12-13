package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.SharedListInviteCode
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListMembership
import com.example.lifeos.domain.repository.SharedListRepository
import javax.inject.Inject

/**
 * Aynı davet koduyla yerel listeyi bulur veya üye olarak oluşturur (G2 / Faz N).
 * Süresi dolmuş yerel davet yenilenmeden yeniden katılım engellenir.
 */
class JoinSharedListByInviteCodeUseCase @Inject constructor(
    private val sharedListRepository: SharedListRepository,
) {
    suspend operator fun invoke(
        inviteCodeRaw: String,
        displayName: String = "Paylaşılan liste",
        nowEpochMs: Long = System.currentTimeMillis(),
    ): SharedList? {
        val code = SharedListInviteCode.normalize(inviteCodeRaw) ?: return null
        sharedListRepository.getSharedListByInviteCode(code)?.let { existing ->
            if (existing.isInviteExpired(nowEpochMs)) return null
            if (existing.isArchived) {
                sharedListRepository.archiveSharedList(existing.id, archived = false)
                return existing.copy(isArchived = false)
            }
            return existing
        }
        val name = displayName.trim().ifEmpty { "Paylaşılan liste" }
        val id = sharedListRepository.insertSharedList(
            SharedList(
                displayName = name,
                inviteCode = code,
                membership = SharedListMembership.MEMBER,
                inviteExpiresAtEpochMs = null,
            ),
        )
        return sharedListRepository.getSharedListById(id)
    }
}
