package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.Place
import kotlinx.coroutines.flow.Flow

interface PlaceRepository {
    fun observeActivePlaces(): Flow<List<Place>>
    fun observeAllPlaces(): Flow<List<Place>>
    suspend fun getAllPlaces(): List<Place>
    suspend fun getPlaceById(id: Long): Place?
    suspend fun getPlaceByKey(key: String): Place?
    suspend fun insertPlace(place: Place): Long
    suspend fun updatePlace(place: Place)
    suspend fun updatePlaceCoordinates(placeKey: String, latitude: Double?, longitude: Double?)
    suspend fun archivePlace(id: Long, archived: Boolean = true)
    suspend fun deletePlace(place: Place)
    suspend fun replaceAllPlaces(places: List<Place>)
}
