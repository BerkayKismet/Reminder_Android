package com.example.lifeos.data.repository

import com.example.lifeos.data.local.dao.PlaceDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.repository.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultPlaceRepository @Inject constructor(
    private val placeDao: PlaceDao,
) : PlaceRepository {

    override fun observeActivePlaces(): Flow<List<Place>> =
        placeDao.observeActivePlaces().map { entities -> entities.map { it.toDomain() } }

    override fun observeAllPlaces(): Flow<List<Place>> =
        placeDao.observeAllPlaces().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllPlaces(): List<Place> =
        placeDao.getAllPlaces().map { it.toDomain() }

    override suspend fun getPlaceById(id: Long): Place? =
        placeDao.getPlaceById(id)?.toDomain()

    override suspend fun getPlaceByKey(key: String): Place? =
        placeDao.getPlaceByKey(key)?.toDomain()

    override suspend fun insertPlace(place: Place): Long =
        placeDao.insertPlace(place.toEntity())

    override suspend fun updatePlace(place: Place) =
        placeDao.updatePlace(place.toEntity())

    override suspend fun updatePlaceCoordinates(placeKey: String, latitude: Double?, longitude: Double?) =
        placeDao.updatePlaceCoordinates(placeKey, latitude, longitude)

    override suspend fun archivePlace(id: Long, archived: Boolean) =
        placeDao.updateArchived(id, archived)

    override suspend fun deletePlace(place: Place) =
        placeDao.deletePlace(place.toEntity())

    override suspend fun replaceAllPlaces(places: List<Place>) {
        placeDao.deleteAllPlaces()
        if (places.isNotEmpty()) {
            placeDao.insertPlaces(places.map { it.toEntity() })
        }
    }
}
