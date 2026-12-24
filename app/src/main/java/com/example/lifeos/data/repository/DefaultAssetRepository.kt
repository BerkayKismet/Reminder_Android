package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.repository.AssetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultAssetRepository @Inject constructor(
    private val database: TaskDatabase,
) : AssetRepository {
    private val assetDao = database.assetDao()

    override fun observeActiveAssets(): Flow<List<Asset>> =
        assetDao.observeActiveAssets().map { entities -> entities.map { it.toDomain() } }

    override fun observeAllAssets(): Flow<List<Asset>> =
        assetDao.observeAllAssets().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllAssets(): List<Asset> =
        assetDao.getAllAssets().map { it.toDomain() }

    override suspend fun getAssetById(id: Long): Asset? =
        assetDao.getAssetById(id)?.toDomain()

    override suspend fun insertAsset(asset: Asset): Long = database.withTransaction {
        assetDao.insertAsset(asset.withInventoryLocation().toEntity())
    }

    override suspend fun updateAsset(asset: Asset) = database.withTransaction {
        assetDao.updateAsset(asset.withInventoryLocation().toEntity())
    }

    private suspend fun Asset.withInventoryLocation(): Asset {
        val room = roomName?.trim()?.takeIf { it.isNotEmpty() }
        val box = boxName?.trim()?.takeIf { it.isNotEmpty() }
        return copy(
            roomName = room,
            boxName = box,
            serialNumber = serialNumber?.trim()?.takeIf { it.isNotEmpty() },
            boxLabelId = box?.let { assetDao.findBoxLabelId(room, it) ?: UUID.randomUUID().toString() },
        )
    }

    override suspend fun archiveAsset(id: Long, archived: Boolean) =
        assetDao.updateArchived(id, archived)

    override suspend fun deleteAsset(asset: Asset) =
        assetDao.deleteAsset(asset.toEntity())

    override suspend fun replaceAllAssets(assets: List<Asset>) {
        assetDao.deleteAllAssets()
        if (assets.isNotEmpty()) {
            assetDao.insertAssets(assets.map { it.toEntity() })
        }
    }
}
