package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind

/**
 * Kişi / varlık / paylaşılan liste bağlama kuralları (Faz D + G2).
 * Arşiv politikası: soft archive + bağlı görevlerde FK null.
 */
object LifeLinkRules {

    fun canLinkToPerson(kind: LifeItemKind): Boolean =
        kind == LifeItemKind.TASK ||
            kind == LifeItemKind.EVENT ||
            kind == LifeItemKind.REMINDER

    fun canLinkToAsset(kind: LifeItemKind): Boolean =
        kind == LifeItemKind.TASK ||
            kind == LifeItemKind.EVENT ||
            kind == LifeItemKind.REMINDER

    fun canLinkToSharedList(kind: LifeItemKind): Boolean =
        kind == LifeItemKind.TASK ||
            kind == LifeItemKind.EVENT ||
            kind == LifeItemKind.REMINDER ||
            kind == LifeItemKind.NOTE

    /**
     * Geçersiz kind veya arşivli hedef için bağ temizlenir.
     */
    fun resolvePersonId(
        kind: LifeItemKind,
        personId: Long?,
        personArchived: Boolean = false,
    ): Long? {
        if (personId == null) return null
        if (personArchived) return null
        if (!canLinkToPerson(kind)) return null
        return personId
    }

    fun resolveAssetId(
        kind: LifeItemKind,
        assetId: Long?,
        assetArchived: Boolean = false,
    ): Long? {
        if (assetId == null) return null
        if (assetArchived) return null
        if (!canLinkToAsset(kind)) return null
        return assetId
    }

    fun resolveSharedListId(
        kind: LifeItemKind,
        sharedListId: Long?,
        listArchived: Boolean = false,
    ): Long? {
        if (sharedListId == null) return null
        if (listArchived) return null
        if (!canLinkToSharedList(kind)) return null
        return sharedListId
    }
}
