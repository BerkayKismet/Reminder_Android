package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SavedView

/** Liste daraltan filtreler; arama metni ve sıralama buraya dahil değildir. */
data class TaskFilters(
    val categoryIds: Set<Long> = emptySet(),
    /** T6: seçilen etiketler birlikte (AND) süzülür. */
    val tags: Set<String> = emptySet(),
    val projectId: Long? = null,
    val gtdStatus: GtdStatus? = null,
    val starredOnly: Boolean = false,
    val archivedOnly: Boolean = false,
    val hideCompleted: Boolean = false,
    /** T7: yer anahtarı (ör. home). */
    val placeKey: String? = null,
    /** T7: tahmini süre üst sınırı (dakika). */
    val maxEstimatedMinutes: Int? = null,
    val itemKind: LifeItemKind? = null,
) {
    /** Etkin filtre sayısı; her kategori ve etiket ayrı sayılır. */
    val activeCount: Int
        get() = categoryIds.size +
            tags.size +
            listOf(
                projectId != null,
                gtdStatus != null,
                starredOnly,
                archivedOnly,
                hideCompleted,
                SavedViewRules.normalizePlaceKey(placeKey) != null,
                SavedViewRules.normalizeMaxMinutes(maxEstimatedMinutes) != null,
                itemKind != null,
            ).count { it }

    val isActive: Boolean
        get() = activeCount > 0

    fun toggleCategory(categoryId: Long): TaskFilters = copy(
        categoryIds = if (categoryId in categoryIds) {
            categoryIds - categoryId
        } else {
            categoryIds + categoryId
        },
    )

    fun toggleTag(tag: String): TaskFilters {
        val key = TaskTagRules.identityKey(tag)
        if (key.isEmpty()) return this
        val existing = tags.find { TaskTagRules.identityKey(it) == key }
        return copy(
            tags = if (existing != null) {
                tags - existing
            } else {
                tags + (TaskTagRules.normalizeDisplay(tag) ?: tag)
            },
        )
    }

    /** Etiket birleştirme sonrası seçili etiketi yeni adına taşır. */
    fun renameTag(from: String, into: String): TaskFilters {
        val key = TaskTagRules.identityKey(from)
        val renamed = tags.map { if (TaskTagRules.identityKey(it) == key) into else it }
        return copy(tags = TaskTagRules.normalizeList(renamed).toSet())
    }

    /** Aynı yer yeniden seçilirse filtre kalkar. */
    fun togglePlaceKey(raw: String?): TaskFilters {
        val normalized = SavedViewRules.normalizePlaceKey(raw)
        val current = SavedViewRules.normalizePlaceKey(placeKey)
        return copy(placeKey = normalized.takeUnless { it == current })
    }

    /** Aynı süre yeniden seçilirse filtre kalkar. */
    fun toggleMaxEstimatedMinutes(raw: Int?): TaskFilters {
        val normalized = SavedViewRules.normalizeMaxMinutes(raw)
        val current = SavedViewRules.normalizeMaxMinutes(maxEstimatedMinutes)
        return copy(maxEstimatedMinutes = normalized.takeUnless { it == current })
    }

    /** Boş kriter veya boş ad için null döner. */
    fun toSavedView(name: String): SavedView? = SavedViewRules.capture(
        name = name,
        categoryIds = categoryIds,
        tags = tags,
        projectId = projectId,
        gtdStatus = gtdStatus,
        showStarredOnly = starredOnly,
        showArchivedOnly = archivedOnly,
        openOnly = hideCompleted,
        placeKey = placeKey,
        maxEstimatedMinutes = maxEstimatedMinutes,
        itemKind = itemKind,
    )

    companion object {
        fun from(view: SavedView): TaskFilters = TaskFilters(
            categoryIds = view.categoryIds,
            tags = view.tags,
            projectId = view.projectId,
            gtdStatus = view.gtdStatus,
            starredOnly = view.showStarredOnly,
            archivedOnly = view.showArchivedOnly,
            hideCompleted = view.openOnly,
            placeKey = view.placeKey,
            maxEstimatedMinutes = view.maxEstimatedMinutes,
            itemKind = view.itemKind,
        )
    }
}
