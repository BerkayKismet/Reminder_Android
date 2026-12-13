package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Ev/İş kartlarını garanti eder; DataStore’daki eski geofence koordinatlarını [places] tablosuna taşır.
 */
class EnsurePlacesUseCase @Inject constructor(
    private val placeRepository: PlaceRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) {
    suspend operator fun invoke() {
        val preferences = userPreferencesRepository.preferencesFlow.first()
        ensureSeed(
            key = SavedPlaceKeys.HOME,
            label = "Ev",
            kind = PlaceKind.HOME,
            latitude = preferences.homeLatitude,
            longitude = preferences.homeLongitude,
        )
        ensureSeed(
            key = SavedPlaceKeys.WORK,
            label = "İş",
            kind = PlaceKind.WORK,
            latitude = preferences.workLatitude,
            longitude = preferences.workLongitude,
        )

        val home = placeRepository.getPlaceByKey(SavedPlaceKeys.HOME)
        val work = placeRepository.getPlaceByKey(SavedPlaceKeys.WORK)
        if (home?.hasCoordinates == true &&
            (preferences.homeLatitude != null || preferences.homeLongitude != null)
        ) {
            userPreferencesRepository.clearHomeLocation()
        }
        if (work?.hasCoordinates == true &&
            (preferences.workLatitude != null || preferences.workLongitude != null)
        ) {
            userPreferencesRepository.clearWorkLocation()
        }
    }

    private suspend fun ensureSeed(
        key: String,
        label: String,
        kind: PlaceKind,
        latitude: Double?,
        longitude: Double?,
    ) {
        val existing = placeRepository.getPlaceByKey(key)
        if (existing == null) {
            placeRepository.insertPlace(
                Place(
                    key = key,
                    label = label,
                    kind = kind,
                    latitude = latitude,
                    longitude = longitude,
                ),
            )
            return
        }
        if (!existing.hasCoordinates && latitude != null && longitude != null) {
            placeRepository.updatePlace(
                existing.copy(latitude = latitude, longitude = longitude),
            )
        }
    }
}
