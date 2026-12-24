package com.example.lifeos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.lifeos.domain.model.SharedListMembership

@Entity(
    tableName = "shared_lists",
    indices = [
        Index(value = ["inviteCode"], unique = true),
        Index(value = ["sourcePackageId"], unique = true),
        Index(value = ["sharingId"], unique = true),
        Index(value = ["isArchived"]),
        Index(value = ["displayName"]),
    ],
)
data class SharedListEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val displayName: String,
    val inviteCode: String,
    val membership: SharedListMembership = SharedListMembership.OWNER,
    val inviteExpiresAtEpochMs: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
    val sourcePackageId: String? = null,
    val sharingId: String? = null,
    val trackedRowsJson: String? = null,
    @ColumnInfo(defaultValue = "0") val sharingPaused: Boolean = false,
    val revokedPackageIdsJson: String? = null,
)
