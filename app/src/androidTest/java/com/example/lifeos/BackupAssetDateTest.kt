package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupCatalogJson
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupAssetDateTest {
    @Test
    fun purchaseDateAndAlertKindSurviveJson() {
        val asset = Asset(id = 3, displayName = "Pasaport", purchaseDate = LocalDate.of(2027, 1, 10))
        val task = Task(
            id = 9,
            title = "Pasaport · yenileme",
            date = LocalDate.of(2030, 1, 10),
            categoryId = 1,
            kind = LifeItemKind.REMINDER,
            assetId = 3,
            assetDateKind = AssetDateKind.RENEWAL,
            remindBeforeOffsets = listOf(0, 30 * 1440),
        )

        val restoredAsset = BackupCatalogJson.assetsFrom(
            JSONArray(BackupCatalogJson.assetsToJson(listOf(asset)).toString()),
        ).single()
        val restored = BackupTaskJson.tasksFrom(
            JSONArray(BackupTaskJson.tasksToJson(listOf(task)).toString()),
        ).single()

        assertEquals(asset.purchaseDate, restoredAsset.purchaseDate)
        assertEquals(AssetDateKind.RENEWAL, restored.assetDateKind)
        assertEquals(task.remindBeforeOffsets, restored.remindBeforeOffsets)
    }

    @Test
    fun oldBackupLoadsWithoutDateFields() {
        val asset = BackupCatalogJson.assetsFrom(JSONArray("""[{"id":7,"displayName":"Matkap"}]""")).single()
        val task = BackupTaskJson.tasksFrom(
            JSONArray("""[{"id":1,"title":"Bakım","categoryId":1,"date":"2027-01-10"}]"""),
        ).single()

        assertNull(asset.purchaseDate)
        assertNull(task.assetDateKind)
    }
}
