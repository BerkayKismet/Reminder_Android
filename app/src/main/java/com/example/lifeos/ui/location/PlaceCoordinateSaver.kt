package com.example.lifeos.ui.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.usecase.EnsurePlacesUseCase
import com.example.lifeos.domain.usecase.UpsertPlaceParams
import com.example.lifeos.domain.usecase.UpsertPlaceUseCase
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class PlaceCoordinateSaver @Inject constructor(
    private val placeRepository: PlaceRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val ensurePlacesUseCase: EnsurePlacesUseCase,
    private val upsertPlaceUseCase: UpsertPlaceUseCase,
    private val contextReminderSync: ContextReminderSync,
    @ApplicationContext private val appContext: Context,
) {
    enum class Outcome {
        SAVED,
        PERMISSION_NEEDED,
    }

    suspend fun save(
        placeKey: String,
        latitude: Double?,
        longitude: Double?,
    ): Outcome {
        val [lat, lng] = resolveCoordinates(latitude, longitude) ?: return Outcome.PERMISSION_NEEDED
        ensurePlacesUseCase()
        val existing = placeRepository.getPlaceByKey(placeKey)
        if (existing == null) {
            val kind = when (placeKey) {
                SavedPlaceKeys.HOME -> PlaceKind.HOME
                SavedPlaceKeys.WORK -> PlaceKind.WORK
                else -> PlaceKind.CUSTOM
            }
            upsertPlaceUseCase(
                UpsertPlaceParams(
                    key = placeKey,
                    label = when (kind) {
                        PlaceKind.HOME -> "Ev"
                        PlaceKind.WORK -> "İş"
                        PlaceKind.CUSTOM -> placeKey
                    },
                    kind = kind,
                    latitude = lat,
                    longitude = lng,
                ),
            )
        } else {
            placeRepository.updatePlace(
                existing.copy(latitude = lat, longitude = lng),
            )
        }
        when (placeKey) {
            SavedPlaceKeys.HOME ->
                userPreferencesRepository.setHomeLocation(lat, lng)
            SavedPlaceKeys.WORK ->
                userPreferencesRepository.setWorkLocation(lat, lng)
        }
        contextReminderSync.sync()
        return Outcome.SAVED
    }

    suspend fun clear(placeKey: String) {
        val place = placeRepository.getPlaceByKey(placeKey) ?: return
        placeRepository.updatePlace(place.copy(latitude = null, longitude = null))
        when (placeKey) {
            SavedPlaceKeys.HOME -> userPreferencesRepository.clearHomeLocation()
            SavedPlaceKeys.WORK -> userPreferencesRepository.clearWorkLocation()
        }
        contextReminderSync.sync()
    }

    private suspend fun resolveCoordinates(
        latitude: Double?,
        longitude: Double?,
    ): Pair<Double, Double>? {
        if ((latitude != null) && (longitude != null)) {
            return latitude to longitude
        }
        if (!hasFineLocationPermission()) return null
        val location = currentLocationOrNull() ?: return null
        return location.latitude to location.longitude
    }

    private fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private suspend fun currentLocationOrNull(): Location? {
        if (!hasFineLocationPermission()) return null
        val client = LocationServices.getFusedLocationProviderClient(appContext)
        return suspendCancellableCoroutine { cont ->
            val cancellation = CancellationTokenSource()
            cont.invokeOnCancellation { cancellation.cancel() }
            try {
                client.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    cancellation.token,
                ).addOnSuccessListener { location ->
                    if (cont.isActive) cont.resume(location)
                }.addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
            } catch (_: SecurityException) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }
}
