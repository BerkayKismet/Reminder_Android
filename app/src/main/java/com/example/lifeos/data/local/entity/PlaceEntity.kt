package com.example.lifeos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.lifeos.domain.model.PlaceKind

@Entity(
    tableName = "places",
    indices = [
        Index(value = ["key"], unique = true),
        Index(value = ["isArchived"]),
        Index(value = ["kind"]),
    ],
)
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val key: String,
    val label: String,
    val kind: PlaceKind = PlaceKind.CUSTOM,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int = 150,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
)
