package com.example.lifeos.domain.model

/**
 * İnce aile panosu — ortak açık işler. Sosyal feed / beğeni yok.
 */
data class FamilyBoard(
    val openItems: List<FamilyBoardItem> = emptyList(),
)

data class FamilyBoardItem(
    val task: Task,
    val sharedList: SharedList,
)
