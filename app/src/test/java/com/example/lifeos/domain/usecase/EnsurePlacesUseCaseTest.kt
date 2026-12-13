package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeUserPreferencesRepository
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EnsurePlacesUseCaseTest {

    @Test
    fun seedsHomeAndWorkFromPreferences() = runBlocking {
        val places = FakePlaceRepository()
        val prefs = FakeUserPreferencesRepository(
            UserPreferences(
                homeLatitude = 41.0,
                homeLongitude = 29.0,
                workLatitude = 40.9,
                workLongitude = 29.1,
            ),
        )
        val useCase = EnsurePlacesUseCase(places, prefs)

        useCase()

        val home = places.getPlaceByKey(SavedPlaceKeys.HOME)
        val work = places.getPlaceByKey(SavedPlaceKeys.WORK)
        assertNotNull(home)
        assertEquals(41.0, home!!.latitude!!, 0.0)
        assertEquals(PlaceKind.HOME, home.kind)
        assertNotNull(work)
        assertEquals(40.9, work!!.latitude!!, 0.0)
        assertNull(prefs.current.homeLatitude)
        assertNull(prefs.current.workLatitude)
    }

    @Test
    fun fillsCoordinatesOnExistingPlaceWithoutCoords() = runBlocking {
        val places = FakePlaceRepository()
        places.insertPlace(
            Place(key = SavedPlaceKeys.HOME, label = "Ev", kind = PlaceKind.HOME),
        )
        val prefs = FakeUserPreferencesRepository(
            UserPreferences(homeLatitude = 42.0, homeLongitude = 28.0),
        )
        val useCase = EnsurePlacesUseCase(places, prefs)

        useCase()

        assertEquals(42.0, places.getPlaceByKey(SavedPlaceKeys.HOME)!!.latitude!!, 0.0)
        assertNull(prefs.current.homeLatitude)
    }

    private class FakePlaceRepository : PlaceRepository {
        private val places = mutableListOf<Place>()
        private var nextId = 1L

        override fun observeActivePlaces(): Flow<List<Place>> =
            flowOf(places.filterNot { it.isArchived })

        override fun observeAllPlaces(): Flow<List<Place>> = flowOf(places)
        override suspend fun getAllPlaces(): List<Place> = places.toList()
        override suspend fun getPlaceById(id: Long): Place? = places.find { it.id == id }
        override suspend fun getPlaceByKey(key: String): Place? = places.find { it.key == key }

        override suspend fun insertPlace(place: Place): Long {
            val id = nextId++
            places += place.copy(id = id)
            return id
        }

        override suspend fun updatePlaceCoordinates(placeKey: String, latitude: Double?, longitude: Double?) {
            val place = getPlaceByKey(placeKey) ?: return
            updatePlace(place.copy(latitude = latitude, longitude = longitude))
        }

        override suspend fun updatePlace(place: Place) {
            val index = places.indexOfFirst { it.id == place.id }
            if (index >= 0) places[index] = place
        }

        override suspend fun archivePlace(id: Long, archived: Boolean) {
            val index = places.indexOfFirst { it.id == id }
            if (index >= 0) places[index] = places[index].copy(isArchived = archived)
        }

        override suspend fun deletePlace(place: Place) {
            places.removeAll { it.id == place.id }
        }

        override suspend fun replaceAllPlaces(places: List<Place>) {
            this.places.clear()
            this.places.addAll(places)
        }
    }

}
