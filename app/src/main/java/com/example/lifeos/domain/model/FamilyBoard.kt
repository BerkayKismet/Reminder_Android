package com.example.lifeos.domain.model

/**
 * İnce aile panosu — ortak açık işler + yerel aktivite özeti.
 * Sosyal feed / beğeni / push yok; sync sonrası yerel truth.
 */
data class FamilyBoard(
    val openItems: List<FamilyBoardItem> = emptyList(),
    /** Son tamamlanan ortak işler (en yeni createdAt üstte; completedAt yok). */
    val recentCompleted: List<FamilyBoardItem> = emptyList(),
    /** Liste bazında açık/tamam sayıları ve en son eklenen başlık. */
    val listActivities: List<SharedListActivity> = emptyList(),
)

data class FamilyBoardItem(
    val task: Task,
    val sharedList: SharedList,
)

data class SharedListActivity(
    val sharedListId: Long,
    val openCount: Int,
    val completedCount: Int,
    val latestTitle: String? = null,
    val latestCreatedAt: Long? = null,
) {
    val totalCount: Int get() = openCount + completedCount
}
