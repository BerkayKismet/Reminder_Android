package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.Asset
import kotlinx.coroutines.flow.Flow

interface AssetRepository {
    fun observeActiveAssets(): Flow<List<Asset>>
    fun observeAllAssets(): Flow<List<Asset>>
    suspend fun getAllAssets(): List<Asset>
    suspend fun getAssetById(id: Long): Asset?
    suspend fun insertAsset(asset: Asset): Long
    suspend fun updateAsset(asset: Asset)
    suspend fun archiveAsset(id: Long, archived: Boolean = true)
    suspend fun deleteAsset(asset: Asset)
    suspend fun replaceAllAssets(assets: List<Asset>)
}
