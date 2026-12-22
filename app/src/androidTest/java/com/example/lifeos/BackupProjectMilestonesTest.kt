package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupCatalogJson
import com.example.lifeos.data.local.Converters
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectMilestone
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BackupProjectMilestonesTest {
    private val milestone = ProjectMilestone(
        id = "ara-teslim",
        title = "Ara teslim",
        date = LocalDate.of(2026, 3, 11),
        taskIds = listOf(2L, 8L),
    )

    @Test
    fun legacyProjectsRestoreWithNoMilestones() {
        val projects = JSONArray("""[{"id":1,"title":"Proje","categoryId":1}]""")
        assertEquals(emptyList<ProjectMilestone>(), BackupCatalogJson.projectsFrom(projects).single().milestones)
    }

    @Test
    fun backupPreservesMilestoneDatesAndTaskIds() {
        val project = Project(id = 1L, title = "Proje", categoryId = 1L, milestones = listOf(milestone))
        assertEquals(listOf(project), BackupCatalogJson.projectsFrom(BackupCatalogJson.projectsToJson(listOf(project))))
    }

    @Test
    fun roomConverterReadsLegacyNullAndPreservesMilestone() {
        val converter = Converters()
        assertNull(converter.toProjectMilestones(null))
        assertEquals(listOf(milestone), converter.toProjectMilestones(converter.fromProjectMilestones(listOf(milestone))))
    }
}
