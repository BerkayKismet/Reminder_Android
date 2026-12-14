package com.example.lifeos.domain.model

/**
 * T7: adlandırılmış ve sabitlenen liste filtresi.
 * Anlık bir görev listesi değil; kriterlere uyan yeni kayıtlar otomatik görünür.
 */
data class SavedView(
    val id: String,
    val name: String,
    val categoryIds: Set<Long> = emptySet(),
    val tags: Set<String> = emptySet(),
    val projectId: Long? = null,
    val gtdStatus: GtdStatus? = null,
    val showStarredOnly: Boolean = false,
    val showArchivedOnly: Boolean = false,
    /** Tamamlanmamış (açık) kayıtlar. */
    val openOnly: Boolean = false,
    /** [SavedPlaceKeys] veya özel yer anahtarı. */
    val placeKey: String? = null,
    /** Üst süre sınırı (dakika); null = sınırsız. */
    val maxEstimatedMinutes: Int? = null,
    val itemKind: LifeItemKind? = null,
)
