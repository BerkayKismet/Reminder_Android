package com.example.lifeos.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.lifeos.domain.model.AssetType
import java.time.LocalDate

@Entity(
    tableName = "assets",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["isArchived"]),
        Index(value = ["nextMaintenanceAt"]),
    ],
)
data class AssetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val displayName: String,
    val assetType: AssetType = AssetType.OTHER,
    val notes: String? = null,
    val nextMaintenanceAt: LocalDate? = null,
    val maintenanceEveryDays: Int? = null,
    val categoryId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
    val roomName: String? = null,
    val boxName: String? = null,
    val serialNumber: String? = null,
    val boxLabelId: String? = null,
    val purchaseDate: LocalDate? = null,
    val maintenanceJson: String? = null,
)
