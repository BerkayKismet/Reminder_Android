package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.repository.PlaceRepository
import javax.inject.Inject

data class UpsertPlaceParams(
    val existingId: Long = 0,
    val key: String? = null,
    val label: String,
    val kind: PlaceKind = PlaceKind.CUSTOM,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int = 150,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

class UpsertPlaceUseCase @Inject constructor(
    private val placeRepository: PlaceRepository,
) {
    suspend operator fun invoke(params: UpsertPlaceParams): Place {
        val label = params.label.trim()
        require(label.isNotEmpty()) { "Yer etiketi boş olamaz" }
        val radius = params.radiusMeters.coerceIn(50, 2000)
        val resolvedKey = when (params.kind) {
            PlaceKind.HOME -> SavedPlaceKeys.HOME
            PlaceKind.WORK -> SavedPlaceKeys.WORK
            PlaceKind.CUSTOM -> {
                val requested = params.key?.trim().orEmpty()
                when {
                    requested.isNotEmpty() &&
                        requested != SavedPlaceKeys.HOME &&
                        requested != SavedPlaceKeys.WORK -> requested
                    params.existingId > 0L -> "custom_${params.existingId}"
                    else -> "custom_pending"
                }
            }
        }
        val draft = Place(
            id = params.existingId,
            key = resolvedKey,
            label = label,
            kind = params.kind,
            latitude = params.latitude,
            longitude = params.longitude,
            radiusMeters = radius,
            createdAt = params.createdAt,
            isArchived = params.isArchived,
        )
        return if (params.existingId == 0L) {
            val id = placeRepository.insertPlace(draft)
            val withId = if (params.kind == PlaceKind.CUSTOM && draft.key == "custom_pending") {
                draft.copy(id = id, key = "custom_$id")
            } else {
                draft.copy(id = id)
            }
            if (withId.key != draft.key) {
                placeRepository.updatePlace(withId)
            }
            withId
        } else {
            placeRepository.updatePlace(draft)
            draft
        }
    }
}
