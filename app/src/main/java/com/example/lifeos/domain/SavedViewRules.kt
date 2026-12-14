package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SavedView
import com.example.lifeos.domain.model.Task
import java.util.UUID

/**
 * T7 kayıtlı görünümler: adlandırma, kriter doğrulama ve canlı eşleşme.
 * Görünüm anlık kopya değildir; [matches] her yeni/güncellenen kayıt için yeniden uygulanır.
 */
object SavedViewRules {
    const val MAX_VIEWS = 20
    const val MAX_NAME_LENGTH = 40
    val DURATION_PRESETS_MINUTES: List<Int> = listOf(15, 30, 60)

    private val whitespace = Regex("\\s+")

    fun normalizeName(raw: String): String? {
        val trimmed = raw.trim().replace(whitespace, " ")
        if (trimmed.isEmpty()) return null
        return trimmed.take(MAX_NAME_LENGTH)
    }

    fun normalizePlaceKey(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() }?.lowercase()

    fun normalizeMaxMinutes(raw: Int?): Int? =
        raw?.takeIf { it > 0 }

    fun hasCriteria(
        categoryIds: Set<Long> = emptySet(),
        tags: Set<String> = emptySet(),
        projectId: Long? = null,
        gtdStatus: GtdStatus? = null,
        showStarredOnly: Boolean = false,
        showArchivedOnly: Boolean = false,
        openOnly: Boolean = false,
        placeKey: String? = null,
        maxEstimatedMinutes: Int? = null,
        itemKind: LifeItemKind? = null,
    ): Boolean {
        return categoryIds.isNotEmpty() ||
            tags.isNotEmpty() ||
            projectId != null ||
            gtdStatus != null ||
            showStarredOnly ||
            showArchivedOnly ||
            openOnly ||
            !normalizePlaceKey(placeKey).isNullOrEmpty() ||
            normalizeMaxMinutes(maxEstimatedMinutes) != null ||
            itemKind != null
    }

    fun hasCriteria(view: SavedView): Boolean = hasCriteria(
        categoryIds = view.categoryIds,
        tags = view.tags,
        projectId = view.projectId,
        gtdStatus = view.gtdStatus,
        showStarredOnly = view.showStarredOnly,
        showArchivedOnly = view.showArchivedOnly,
        openOnly = view.openOnly,
        placeKey = view.placeKey,
        maxEstimatedMinutes = view.maxEstimatedMinutes,
        itemKind = view.itemKind,
    )

    /**
     * Mevcut filtrelerden adlandırılmış görünüm üretir.
     * Boş kriter veya boş ad için null döner.
     */
    fun capture(
        name: String,
        categoryIds: Set<Long> = emptySet(),
        tags: Collection<String> = emptySet(),
        projectId: Long? = null,
        gtdStatus: GtdStatus? = null,
        showStarredOnly: Boolean = false,
        showArchivedOnly: Boolean = false,
        openOnly: Boolean = false,
        placeKey: String? = null,
        maxEstimatedMinutes: Int? = null,
        itemKind: LifeItemKind? = null,
        id: String = UUID.randomUUID().toString(),
    ): SavedView? {
        val normalizedName = normalizeName(name) ?: return null
        val normalizedTags = TaskTagRules.normalizeList(tags.toList()).toSet()
        val normalizedPlace = normalizePlaceKey(placeKey)
        val normalizedMax = normalizeMaxMinutes(maxEstimatedMinutes)
        if (!hasCriteria(
                categoryIds = categoryIds,
                tags = normalizedTags,
                projectId = projectId,
                gtdStatus = gtdStatus,
                showStarredOnly = showStarredOnly,
                showArchivedOnly = showArchivedOnly,
                openOnly = openOnly,
                placeKey = normalizedPlace,
                maxEstimatedMinutes = normalizedMax,
                itemKind = itemKind,
            )
        ) {
            return null
        }
        return SavedView(
            id = id.ifBlank { UUID.randomUUID().toString() },
            name = normalizedName,
            categoryIds = categoryIds,
            tags = normalizedTags,
            projectId = projectId,
            gtdStatus = gtdStatus,
            showStarredOnly = showStarredOnly,
            showArchivedOnly = showArchivedOnly,
            openOnly = openOnly,
            placeKey = normalizedPlace,
            maxEstimatedMinutes = normalizedMax,
            itemKind = itemKind,
        )
    }

    /** Kayıt görünüm kriterlerine uyuyor mu (canlı süzme). */
    fun matches(task: Task, view: SavedView): Boolean {
        if (view.showArchivedOnly) {
            if (!task.isArchived) return false
        } else if (task.isArchived) {
            return false
        }
        if (view.categoryIds.isNotEmpty() && task.categoryId !in view.categoryIds) {
            return false
        }
        if (view.tags.isNotEmpty() && !TaskTagRules.matchesAll(task.tags, view.tags)) {
            return false
        }
        view.projectId?.let { if (task.projectId != it) return false }
        view.gtdStatus?.let { if (task.gtdStatus != it) return false }
        view.itemKind?.let { if (task.kind != it) return false }
        if (view.showStarredOnly && !task.isStarred) return false
        if (view.openOnly && task.isCompleted) return false
        normalizePlaceKey(view.placeKey)?.let { required ->
            if (normalizePlaceKey(task.placeKey) != required) return false
        }
        normalizeMaxMinutes(view.maxEstimatedMinutes)?.let { max ->
            val minutes = task.estimatedMinutes?.takeIf { it > 0 } ?: return false
            if (minutes > max) return false
        }
        return true
    }

    fun sameCriteria(a: SavedView, b: SavedView): Boolean {
        return a.categoryIds == b.categoryIds &&
            TaskTagRules.normalizeList(a.tags.toList()).toSet() ==
            TaskTagRules.normalizeList(b.tags.toList()).toSet() &&
            a.projectId == b.projectId &&
            a.gtdStatus == b.gtdStatus &&
            a.showStarredOnly == b.showStarredOnly &&
            a.showArchivedOnly == b.showArchivedOnly &&
            a.openOnly == b.openOnly &&
            normalizePlaceKey(a.placeKey) == normalizePlaceKey(b.placeKey) &&
            normalizeMaxMinutes(a.maxEstimatedMinutes) ==
            normalizeMaxMinutes(b.maxEstimatedMinutes) &&
            a.itemKind == b.itemKind
    }

    fun upsert(existing: List<SavedView>, view: SavedView): List<SavedView> {
        val without = existing.filterNot { it.id == view.id }
        val next = without + view
        return next.takeLast(MAX_VIEWS)
    }

    fun remove(existing: List<SavedView>, viewId: String): List<SavedView> =
        existing.filterNot { it.id == viewId }
}
