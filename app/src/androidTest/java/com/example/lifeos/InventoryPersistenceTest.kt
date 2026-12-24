package com.example.lifeos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupCatalogJson
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.data.repository.DefaultAssetRepository
import com.example.lifeos.domain.InventoryBoxLabel
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Task
import com.example.lifeos.platform.attachment.InventoryQr
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InventoryPersistenceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun sameBoxSharesLabelAndMovingAnAssetKeepsItsMaintenanceTask() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val repository = DefaultAssetRepository(db)
            val drill = Asset(displayName = "Matkap", roomName = " Depo ", boxName = "Aletler", serialNumber = "SN-92")
            val (drillId, otherId) = listOf(drill, drill.copy(displayName = "Tornavida"))
                .map { asset -> async { repository.insertAsset(asset) } }.awaitAll()
            val stored = checkNotNull(repository.getAssetById(drillId))
            val boxId = checkNotNull(stored.boxLabelId)
            assertEquals(boxId, repository.getAssetById(otherId)?.boxLabelId)

            val categoryId = db.categoryDao().insertCategory(Category(name = "Bakım", color = 0xFF000000).toEntity())
            val task = Task(title = "Matkap bakımı", categoryId = categoryId, assetId = drillId)
            val taskId = db.taskDao().insertTask(task.toEntity())
            repository.updateAsset(stored.copy(roomName = "Atölye"))
            val moved = checkNotNull(repository.getAssetById(drillId))
            assertEquals("Atölye", moved.roomName)
            assertNotEquals(boxId, moved.boxLabelId)
            assertEquals(drillId, db.taskDao().getTaskById(taskId)?.assetId)
            assertEquals(boxId, repository.getAssetById(otherId)?.boxLabelId)

            val backup = BackupCatalogJson.assetsToJson(listOf(moved))
            assertEquals(moved, BackupCatalogJson.assetsFrom(JSONArray(backup.toString())).single())
        } finally {
            db.close()
        }
    }

    @Test
    fun oldBackupLoadsWithoutInventoryFields() {
        val old = JSONArray("""[{"id":7,"displayName":"Matkap","boxName":null}]""")
        val asset = BackupCatalogJson.assetsFrom(old).single()
        assertEquals(7L, asset.id)
        assertEquals("Matkap", asset.displayName)
        assertNull(asset.roomName)
        assertNull(asset.boxName)
        assertNull(asset.boxLabelId)
        assertNull(asset.serialNumber)
    }

    @Test
    fun printablePdfContainsScannableBoxLabel() = runBlocking {
        val file = File.createTempFile("inventory-label", ".pdf", context.cacheDir)
        try {
            val id = "6beb7851-b445-4779-881c-4de86aa6ea08"
            assertTrue(InventoryQr.writePdf(context.contentResolver, Uri.fromFile(file), id))
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
                pdf.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    try {
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        assertEquals(id, InventoryQr.readCameraPreview(bitmap)?.let(InventoryBoxLabel::idFrom))
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
        } finally {
            file.delete()
        }
        Unit
    }
}
