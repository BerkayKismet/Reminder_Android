package com.example.lifeos.domain.model

import java.time.LocalDate

/**
 * Bakım / envanter kartı (finans uygulaması değil).
 */
data class Asset(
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
    val maintenance: AssetMaintenance = AssetMaintenance(),
)
