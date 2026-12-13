package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.repository.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpsertPlaceUseCaseTest {
    @Test
    fun insertCustom_assignsStableKey() = runBlocking {
        val repo = FakePlaceRepository()
        val useCase = UpsertPlaceUseCase(repo)
        val saved = useCase(
            UpsertPlaceParams(
                label = "Market",
                kind = PlaceKind.CUSTOM,
                latitude = 41.0,
                longitude = 29.0,
            ),
        )
        assertTrue(saved.id > 0L)
        assertEquals("custom_${saved.id}", saved.key)
        assertEquals(PlaceKind.CUSTOM, saved.kind)
    }

    @Test
    fun insertHome_usesHomeKey() = runBlocking {
        val repo = FakePlaceRepository()
        val useCase = UpsertPlaceUseCase(repo)
        val saved = useCase(
            UpsertPlaceParams(
                label = "Ev",
                kind = PlaceKind.HOME,
                latitude = 40.0,
                longitude = 28.0,
            ),
        )
        assertEquals(SavedPlaceKeys.HOME, saved.key)
    }

    private class FakePlaceRepository : PlaceRepository {
        private val places = mutableListOf<Place>()
        private var nextId = 1L

        override fun observeActivePlaces(): Flow<List<Place>> = flowOf(places.filterNot { it.isArchived })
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
