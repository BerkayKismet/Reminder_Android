package com.example.lifeos.domain

import com.example.lifeos.domain.model.Asset

object InventoryBoxLabel {
    private const val PREFIX = "lifeos:inventory-box:"
    private val idPattern = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")

    fun isValidId(id: String): Boolean = idPattern.matches(id)

    fun encode(id: String): String {
        require(isValidId(id))
        return PREFIX + id
    }

    fun idFrom(code: String): String? =
        code.takeIf { it.startsWith(PREFIX) }
            ?.removePrefix(PREFIX)
            ?.takeIf(::isValidId)
}

fun List<Asset>.searchInventory(query: String, boxLabelId: String? = null): List<Asset> {
    val term = query.trim()
    return filter { asset ->
        !asset.isArchived &&
            (boxLabelId == null || asset.boxLabelId == boxLabelId) &&
            listOfNotNull(asset.displayName, asset.roomName, asset.boxName, asset.serialNumber)
                .any { it.contains(term, ignoreCase = true) }
    }
}
