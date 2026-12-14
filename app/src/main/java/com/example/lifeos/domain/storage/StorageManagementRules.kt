package com.example.lifeos.domain.storage

/**
 * Depolama yönetimi (S9): ek dosyalarını boyuta ve bağlı kayda göre sınıflandırır.
 * Temizlik yalnızca orphan (diskte var, DB’de yok) dosyaları siler; kullanımda olanlar korunur.
 */
data class DiskFileRef(
    val relativePath: String,
    val sizeBytes: Long,
)

enum class StorageLinkKind {
    TASK,
    PERSON,
    ASSET,
    PROJECT,
}

enum class StorageFileStatus {
    IN_USE,
    ORPHAN,
}

data class StorageAttachmentRef(
    val id: Long,
    val displayName: String,
    val relativePath: String,
    val sizeBytes: Long,
    val linkKind: StorageLinkKind,
    val linkTitle: String?,
)

data class StorageInventoryEntry(
    val relativePath: String,
    val displayName: String,
    val sizeBytes: Long,
    val status: StorageFileStatus,
    val attachmentId: Long? = null,
    val linkKind: StorageLinkKind? = null,
    val linkTitle: String? = null,
)

data class StorageInventory(
    val entries: List<StorageInventoryEntry>,
) {
    val inUseEntries: List<StorageInventoryEntry>
        get() = entries.filter { it.status == StorageFileStatus.IN_USE }

    val orphanEntries: List<StorageInventoryEntry>
        get() = entries.filter { it.status == StorageFileStatus.ORPHAN }

    val totalBytes: Long
        get() = entries.sumOf { it.sizeBytes.coerceAtLeast(0L) }

    val inUseBytes: Long
        get() = inUseEntries.sumOf { it.sizeBytes.coerceAtLeast(0L) }

    val orphanBytes: Long
        get() = orphanEntries.sumOf { it.sizeBytes.coerceAtLeast(0L) }
}

data class StorageCleanupPreview(
    val candidates: List<StorageInventoryEntry>,
    val reclaimableBytes: Long,
) {
    init {
        require(candidates.all { it.status == StorageFileStatus.ORPHAN }) {
            "Temizlik adayları yalnızca orphan olabilir"
        }
        require(reclaimableBytes == candidates.sumOf { it.sizeBytes.coerceAtLeast(0L) }) {
            "reclaimableBytes aday toplamıyla uyuşmalı"
        }
    }

    val isEmpty: Boolean
        get() = candidates.isEmpty()
}

object StorageManagementRules {
    fun normalizePath(path: String): String = path.replace('\\', '/').trim()

    fun buildInventory(
        diskFiles: List<DiskFileRef>,
        attachments: List<StorageAttachmentRef>,
    ): StorageInventory {
        val attachmentByPath = attachments.associateBy { normalizePath(it.relativePath) }
        val diskByPath = diskFiles
            .map { DiskFileRef(normalizePath(it.relativePath), it.sizeBytes.coerceAtLeast(0L)) }
            .filter { it.relativePath.isNotEmpty() }
            .associateBy { it.relativePath }

        val entries = buildList {
            for (att in attachments) {
                val path = normalizePath(att.relativePath)
                if (path.isEmpty()) continue
                val disk = diskByPath[path]
                add(
                    StorageInventoryEntry(
                        relativePath = path,
                        displayName = att.displayName.trim()
                            .ifEmpty { path.substringAfterLast('/') },
                        sizeBytes = disk?.sizeBytes ?: att.sizeBytes.coerceAtLeast(0L),
                        status = StorageFileStatus.IN_USE,
                        attachmentId = att.id,
                        linkKind = att.linkKind,
                        linkTitle = att.linkTitle?.trim()?.takeIf { it.isNotEmpty() },
                    ),
                )
            }
            for ((path, disk) in diskByPath) {
                if (path !in attachmentByPath) {
                    add(
                        StorageInventoryEntry(
                            relativePath = path,
                            displayName = path.substringAfterLast('/'),
                            sizeBytes = disk.sizeBytes,
                            status = StorageFileStatus.ORPHAN,
                        ),
                    )
                }
            }
        }

        return StorageInventory(entries = sortBySizeDescending(entries))
    }

    fun sortBySizeDescending(entries: List<StorageInventoryEntry>): List<StorageInventoryEntry> =
        entries.sortedWith(
            compareByDescending<StorageInventoryEntry> { it.sizeBytes }
                .thenBy { it.displayName.lowercase() }
                .thenBy { it.relativePath },
        )

    fun cleanupPreview(inventory: StorageInventory): StorageCleanupPreview {
        val candidates = inventory.orphanEntries
        return StorageCleanupPreview(
            candidates = candidates,
            reclaimableBytes = candidates.sumOf { it.sizeBytes.coerceAtLeast(0L) },
        )
    }

    /**
     * İstenen yollardan yalnızca orphan olanları döner.
     * Kullanımdaki (IN_USE) dosyalar asla silinmez.
     */
    fun safeDeletePaths(
        requestedPaths: Collection<String>,
        inventory: StorageInventory,
    ): List<String> {
        val inUse = inventory.inUseEntries.map { it.relativePath }.toSet()
        val orphans = inventory.orphanEntries.map { it.relativePath }.toSet()
        return requestedPaths
            .map(::normalizePath)
            .filter { it.isNotEmpty() }
            .distinct()
            .filter { path -> path in orphans && path !in inUse }
    }

    fun safeDeletePaths(
        preview: StorageCleanupPreview,
        inventory: StorageInventory,
    ): List<String> =
        safeDeletePaths(preview.candidates.map { it.relativePath }, inventory)
}
