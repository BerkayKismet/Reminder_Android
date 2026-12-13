package com.example.lifeos.domain.model

/**
 * Kayıtlı konum kartı (Ev / İş / özel). Görevler [Task.placeKey] ile bağlanır.
 */
data class Place(
    val id: Long = 0,
    /** Kararlı anahtar: [SavedPlaceKeys.HOME], [SavedPlaceKeys.WORK] veya custom_* */
    val key: String,
    val label: String,
    val kind: PlaceKind = PlaceKind.CUSTOM,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int = 150,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null
}
