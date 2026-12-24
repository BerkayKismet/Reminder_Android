package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ArchiveAssetUseCaseTest {

    @Test
    fun archivesAssetAndClearsTaskLinks() = runBlocking {
        val assets = FakeAssetRepository()
        val tasks = FakeTaskRepository()
        val assetId = assets.insertAsset(
            Asset(displayName = "Araba", assetType = AssetType.VEHICLE),
        )
        val linked = tasks.insertTask(
            Task(
                title = "Muayene",
                date = LocalDate.of(2026, 4, 1),
                categoryId = 1L,
                kind = LifeItemKind.REMINDER,
                assetId = assetId,
            )
        )
        val useCase = ArchiveAssetUseCase(assets, tasks)

        assertTrue(useCase(assetId)!!.isEmpty())

        assertTrue(assets.getAssetById(assetId)!!.isArchived)
        assertNull(tasks.getTaskById(linked.id)?.assetId)
    }
}
