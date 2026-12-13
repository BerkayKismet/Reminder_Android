package com.example.lifeos.domain

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.repository.AssetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Use case testleri için bellek içi [AssetRepository]. */
class FakeAssetRepository : AssetRepository {
    private val assets = mutableListOf<Asset>()
    private val flow = MutableStateFlow<List<Asset>>(emptyList())
    private var nextId = 1L

    private fun publish() {
        flow.value = assets.sortedBy { it.displayName }
    }

    override fun observeActiveAssets(): Flow<List<Asset>> =
        MutableStateFlow(assets.filter { !it.isArchived }.sortedBy { it.displayName })

    override fun observeAllAssets(): Flow<List<Asset>> = flow

    override suspend fun getAllAssets(): List<Asset> = assets.toList()

    override suspend fun getAssetById(id: Long): Asset? = assets.find { it.id == id }

    override suspend fun insertAsset(asset: Asset): Long {
        val id = if (asset.id == 0L) nextId++ else asset.id
        assets.removeAll { it.id == id }
        assets += asset.copy(id = id)
        publish()
        return id
    }

    override suspend fun updateAsset(asset: Asset) {
        assets.removeAll { it.id == asset.id }
        assets += asset
        publish()
    }

    override suspend fun archiveAsset(id: Long, archived: Boolean) {
        val index = assets.indexOfFirst { it.id == id }
        if (index >= 0) {
            assets[index] = assets[index].copy(isArchived = archived)
            publish()
        }
    }

    override suspend fun deleteAsset(asset: Asset) {
        assets.removeAll { it.id == asset.id }
        publish()
    }

    override suspend fun replaceAllAssets(assets: List<Asset>) {
        this.assets.clear()
        this.assets += assets
        nextId = (assets.maxOfOrNull { it.id } ?: 0L) + 1L
        publish()
    }
}
