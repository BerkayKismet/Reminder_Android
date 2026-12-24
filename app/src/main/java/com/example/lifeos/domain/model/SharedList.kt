package com.example.lifeos.domain.model

/**
 * Paylaşılan liste — aile / ev listesi; sosyal feed veya hesap grafı değil.
 * [inviteCode] cihazlar arası kimlik; [membership] yerel sahip/üye rolü.
 * [inviteExpiresAtEpochMs] null değilse davet süresi dolmuş sayılır.
 */
data class SharedList(
    val id: Long = 0,
    val displayName: String,
    val inviteCode: String,
    val membership: SharedListMembership = SharedListMembership.OWNER,
    val inviteExpiresAtEpochMs: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
    val sourcePackageId: String? = null,
    val sharingId: String? = null,
    val trackedRows: List<SharedListTrackedRow> = emptyList(),
    val sharingPaused: Boolean = false,
    val revokedPackageIds: Set<String> = emptySet(),
) {
    fun isInviteExpired(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        val expires = inviteExpiresAtEpochMs ?: return false
        return nowEpochMs > expires
    }
}
