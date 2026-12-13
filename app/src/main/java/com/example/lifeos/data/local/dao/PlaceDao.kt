package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Transaction
import com.example.lifeos.data.local.entity.PlaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places WHERE isArchived = 0 ORDER BY kind ASC, label ASC")
    fun observeActivePlaces(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places ORDER BY kind ASC, label ASC")
    fun observeAllPlaces(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places ORDER BY kind ASC, label ASC")
    suspend fun getAllPlaces(): List<PlaceEntity>

    @Query("SELECT * FROM places WHERE id = :id LIMIT 1")
    suspend fun getPlaceById(id: Long): PlaceEntity?

    @Query("SELECT * FROM places WHERE `key` = :placeKey LIMIT 1")
    suspend fun getPlaceByKey(placeKey: String): PlaceEntity?

    @Insert
    suspend fun insertPlace(place: PlaceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaces(places: List<PlaceEntity>)

    @Update
    suspend fun updatePlace(place: PlaceEntity)

    @Transaction
    suspend fun updatePlaceCoordinates(placeKey: String, latitude: Double?, longitude: Double?) {
        updateCoordinates(placeKey, latitude, longitude)
        updateReminderCoordinates(placeKey, latitude, longitude)
    }

    @Query("UPDATE places SET latitude = :latitude, longitude = :longitude WHERE `key` = :placeKey")
    suspend fun updateCoordinates(placeKey: String, latitude: Double?, longitude: Double?)

    @Query("""
        UPDATE tasks SET latitude = :latitude, longitude = :longitude
        WHERE placeKey = :placeKey AND kind = 'REMINDER' AND contextTrigger IN ('ARRIVE', 'EXIT')
          AND isArchived = 0 AND isSkipped = 0 AND isCompleted = 0
    """)
    suspend fun updateReminderCoordinates(placeKey: String, latitude: Double?, longitude: Double?)

    @Query("UPDATE places SET isArchived = :archived WHERE id = :id")
    suspend fun updateArchived(id: Long, archived: Boolean)

    @Delete
    suspend fun deletePlace(place: PlaceEntity)

    @Query("DELETE FROM places")
    suspend fun deleteAllPlaces()
}
