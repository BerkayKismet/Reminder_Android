package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LinkTaskAssetUseCaseTest {

    @Test
    fun linksTaskToActiveAsset() = runBlocking {
        val assets = FakeAssetRepository()
        val tasks = FakeTaskRepository()
        val assetId = assets.insertAsset(Asset(displayName = "Araba"))
        val task = tasks.insertTask(
            Task(
                title = "Bakım",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
            ),
        )
        val useCase = LinkTaskAssetUseCase(tasks, assets)

        val linked = useCase(task.id, assetId)

        assertEquals(assetId, linked?.assetId)
        assertEquals(assetId, tasks.getTaskById(task.id)?.assetId)
    }

    @Test
    fun rejectsLinkForNoteKind() = runBlocking {
        val assets = FakeAssetRepository()
        val tasks = FakeTaskRepository()
        val assetId = assets.insertAsset(Asset(displayName = "Laptop"))
        val note = tasks.insertTask(
            Task(
                title = "Not",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.NOTE,
                hasNotification = false,
            ),
        )
        val useCase = LinkTaskAssetUseCase(tasks, assets)

        assertNull(useCase(note.id, assetId)?.assetId)
        assertNull(tasks.getTaskById(note.id)?.assetId)
    }

    @Test
    fun rejectsLinkToArchivedAsset() = runBlocking {
        val assets = FakeAssetRepository()
        val tasks = FakeTaskRepository()
        val assetId = assets.insertAsset(Asset(displayName = "Eski", isArchived = true))
        val task = tasks.insertTask(
            Task(
                title = "Görev",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
            ),
        )
        val useCase = LinkTaskAssetUseCase(tasks, assets)

        assertNull(useCase(task.id, assetId)?.assetId)
    }
}
