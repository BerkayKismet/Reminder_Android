package com.example.lifeos.domain

import com.example.lifeos.domain.model.Asset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InventoryTest {
    private val labelId = "6beb7851-b445-4779-881c-4de86aa6ea08"
    private val drill = Asset(
        id = 1,
        displayName = "Matkap",
        roomName = "Depo",
        boxName = "Aletler",
        serialNumber = "SN-92",
        boxLabelId = labelId,
    )
    private val inventory = listOf(
        drill,
        drill.copy(id = 2, isArchived = true),
        Asset(id = 3, displayName = "Tencere", roomName = "Mutfak"),
    )

    @Test
    fun labelOpensOnlyActiveItemsInTheMatchingBox() {
        val code = InventoryBoxLabel.encode(labelId)
        assertEquals("lifeos:inventory-box:$labelId", code)
        assertEquals(listOf(drill), inventory.searchInventory("", InventoryBoxLabel.idFrom(code)))
    }

    @Test
    fun missingLabelCanBeFollowedByManualSearch() {
        val missing = "066d4331-6231-4cc4-8304-9749a268c712"
        assertTrue(inventory.searchInventory("", missing).isEmpty())
        assertNull(InventoryBoxLabel.idFrom("https://example.org/$labelId"))
        assertNull(InventoryBoxLabel.idFrom("lifeos:inventory-box:$labelId?room=Depo"))
        assertEquals(listOf(drill), inventory.searchInventory(" depo "))
        assertEquals(listOf(drill), inventory.searchInventory("sn-92"))
        assertEquals(listOf(drill), inventory.searchInventory("aletler"))
    }
}
