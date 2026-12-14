package com.example.lifeos.domain.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageManagementRulesTest {

    @Test
    fun inventory_sortsBySizeAndLabelsLinkedRecords() {
        val inventory = StorageManagementRules.buildInventory(
            diskFiles = listOf(
                DiskFileRef("attachments/big.pdf", 5_000),
                DiskFileRef("attachments/orphan.bin", 900),
                DiskFileRef("attachments/small.jpg", 100),
            ),
            attachments = listOf(
                StorageAttachmentRef(
                    id = 1,
                    displayName = "Fiş",
                    relativePath = "attachments/big.pdf",
                    sizeBytes = 5_000,
                    linkKind = StorageLinkKind.TASK,
                    linkTitle = "Market",
                ),
                StorageAttachmentRef(
                    id = 2,
                    displayName = "Foto",
                    relativePath = "attachments/small.jpg",
                    sizeBytes = 100,
                    linkKind = StorageLinkKind.PERSON,
                    linkTitle = "Anne",
                ),
            ),
        )

        assertEquals(3, inventory.entries.size)
        assertEquals("attachments/big.pdf", inventory.entries[0].relativePath)
        assertEquals(StorageFileStatus.IN_USE, inventory.entries[0].status)
        assertEquals("Market", inventory.entries[0].linkTitle)
        assertEquals(StorageFileStatus.ORPHAN, inventory.entries[1].status)
        assertEquals("attachments/orphan.bin", inventory.entries[1].relativePath)
        assertEquals(5_100L, inventory.inUseBytes)
        assertEquals(900L, inventory.orphanBytes)
        assertEquals(6_000L, inventory.totalBytes)
    }

    @Test
    fun cleanupPreview_listsOnlyOrphans() {
        val inventory = StorageManagementRules.buildInventory(
            diskFiles = listOf(
                DiskFileRef("attachments/used.pdf", 200),
                DiskFileRef("attachments/leftover.bin", 50),
            ),
            attachments = listOf(
                StorageAttachmentRef(
                    id = 1,
                    displayName = "used.pdf",
                    relativePath = "attachments/used.pdf",
                    sizeBytes = 200,
                    linkKind = StorageLinkKind.ASSET,
                    linkTitle = "Laptop",
                ),
            ),
        )

        val preview = StorageManagementRules.cleanupPreview(inventory)

        assertEquals(1, preview.candidates.size)
        assertEquals("attachments/leftover.bin", preview.candidates.single().relativePath)
        assertEquals(50L, preview.reclaimableBytes)
        assertTrue(preview.candidates.all { it.status == StorageFileStatus.ORPHAN })
    }

    @Test
    fun safeDeletePaths_neverDeletesInUseFiles() {
        val inventory = StorageManagementRules.buildInventory(
            diskFiles = listOf(
                DiskFileRef("attachments/keep.pdf", 10),
                DiskFileRef("attachments/gone.bin", 20),
            ),
            attachments = listOf(
                StorageAttachmentRef(
                    id = 1,
                    displayName = "keep.pdf",
                    relativePath = "attachments/keep.pdf",
                    sizeBytes = 10,
                    linkKind = StorageLinkKind.PROJECT,
                    linkTitle = "Taşınma",
                ),
            ),
        )
        val preview = StorageManagementRules.cleanupPreview(inventory)

        val safe = StorageManagementRules.safeDeletePaths(
            requestedPaths = listOf(
                "attachments/keep.pdf",
                "attachments/gone.bin",
                "attachments/unknown.bin",
            ),
            inventory = inventory,
        )

        assertEquals(listOf("attachments/gone.bin"), safe)
        assertEquals(
            listOf("attachments/gone.bin"),
            StorageManagementRules.safeDeletePaths(preview, inventory),
        )
    }

    @Test
    fun emptyDiskAndDb_produceEmptyInventoryAndPreview() {
        val inventory = StorageManagementRules.buildInventory(emptyList(), emptyList())
        assertTrue(inventory.entries.isEmpty())
        assertTrue(StorageManagementRules.cleanupPreview(inventory).isEmpty)
    }
}
