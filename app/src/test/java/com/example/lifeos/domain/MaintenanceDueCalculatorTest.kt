package com.example.lifeos.domain

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MaintenanceDueCalculatorTest {

    private val today = LocalDate.of(2026, 3, 10)

    @Test
    fun dueWhenWithinLookahead() {
        val asset = Asset(
            displayName = "Araba",
            assetType = AssetType.VEHICLE,
            nextMaintenanceAt = today.plusDays(10),
        )
        assertTrue(MaintenanceDueCalculator.isDue(asset, today))
    }

    @Test
    fun notDueBeyondLookahead() {
        val asset = Asset(
            displayName = "Araba",
            nextMaintenanceAt = today.plusDays(20),
        )
        assertFalse(MaintenanceDueCalculator.isDue(asset, today))
    }

    @Test
    fun overdueIsDue() {
        val asset = Asset(
            displayName = "Bitki",
            assetType = AssetType.PLANT,
            nextMaintenanceAt = today.minusDays(1),
        )
        assertTrue(MaintenanceDueCalculator.isDue(asset, today))
    }

    @Test
    fun filterOrdersByDate() {
        val later = Asset(
            id = 2,
            displayName = "B",
            nextMaintenanceAt = today.plusDays(5),
        )
        val sooner = Asset(
            id = 1,
            displayName = "A",
            nextMaintenanceAt = today.plusDays(1),
        )
        val result = MaintenanceDueCalculator.filterDue(listOf(later, sooner), today)
        assertEquals(listOf(1L, 2L), result.map { it.id })
    }
}
