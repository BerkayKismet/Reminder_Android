package com.example.lifeos.data.backup

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalProgressEntry
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonContact
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectMilestone
import com.example.lifeos.domain.model.SharedList
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Yedek bölümleri metne yazılıp geri okunur; bozuk satırlar geri yüklemeye girmez. */
class BackupCatalogRecordJsonTest {
    private val date = LocalDate.of(2026, 4, 1)

    private fun JSONArray.reparsed() = JSONArray(toString())

    @Test
    fun peopleAndAssetsRoundTrip() {
        val person = Person(
            id = 1,
            displayName = "Ayşe",
            birthday = date,
            preferredContactEveryDays = 14,
            contactHistory = listOf(PersonContact("c", date, "not")),
            createdAt = 1,
        )
        val asset = Asset(id = 2, displayName = "Araç", roomName = "Garaj", categoryId = 3, createdAt = 2)

        val people = BackupCatalogJson.peopleToJson(listOf(person)).reparsed()
        val assets = BackupCatalogJson.assetsToJson(listOf(asset)).reparsed()

        assertEquals(listOf(person), BackupCatalogJson.peopleFrom(people))
        assertEquals(listOf(asset), BackupCatalogJson.assetsFrom(assets))
    }

    @Test
    fun projectsGoalsPlacesAndSharedListsRoundTrip() {
        val project = Project(
            id = 1,
            title = "Taşınma",
            categoryId = 2,
            targetDate = date,
            milestones = listOf(ProjectMilestone("m", "Koli", date, listOf(4))),
            createdAt = 1,
        )
        val goal = Goal(
            id = 3,
            title = "Koşu",
            categoryId = 2,
            projectId = 1,
            metricTarget = 100,
            currentValue = 5,
            startDate = date,
            createdAt = 1,
            progressHistory = listOf(GoalProgressEntry(date, 5)),
        )
        val place = Place(id = 4, key = "home", label = "Ev", latitude = 41.0, longitude = 29.0, createdAt = 1)
        val list = SharedList(id = 5, displayName = "Market", inviteCode = "ABC123", createdAt = 1)

        assertEquals(
            listOf(project),
            BackupCatalogJson.projectsFrom(BackupCatalogJson.projectsToJson(listOf(project)).reparsed()),
        )
        assertEquals(
            listOf(goal),
            BackupCatalogJson.goalsFrom(BackupCatalogJson.goalsToJson(listOf(goal)).reparsed()),
        )
        assertEquals(
            listOf(place),
            BackupCatalogJson.placesFrom(BackupCatalogJson.placesToJson(listOf(place)).reparsed()),
        )
        assertEquals(
            listOf(list),
            BackupCatalogJson.sharedListsFrom(BackupCatalogJson.sharedListsToJson(listOf(list)).reparsed()),
        )
    }

    @Test
    fun catalogRowsWithoutRequiredNamesAreSkipped() {
        val rows = JSONArray("""[{"id":1,"displayName":" ","title":" "},5]""")

        assertEquals(emptyList<Person>(), BackupCatalogJson.peopleFrom(rows))
        assertEquals(emptyList<Asset>(), BackupCatalogJson.assetsFrom(rows))
        assertEquals(emptyList<Project>(), BackupCatalogJson.projectsFrom(rows))
        assertEquals(emptyList<Goal>(), BackupCatalogJson.goalsFrom(rows))
        assertEquals(emptyList<Place>(), BackupCatalogJson.placesFrom(rows))
        assertEquals(emptyList<SharedList>(), BackupCatalogJson.sharedListsFrom(rows))
    }

    @Test
    fun journalExpenseAndHabitLogsRoundTrip() {
        val journal = JournalEntry(id = 1, entryDate = date, body = "Bugün", createdAt = 1, updatedAt = 2)
        val expense = ExpenseLog(id = 2, amountMinor = 1250, merchant = "Fırın", loggedAt = date, createdAt = 1)
        val habit = HabitCompletion(
            id = 3, habitId = 9, date = date, completedAt = 1, count = 5, amounts = listOf(2, 1), quickAmount = 2,
        )

        assertEquals(
            listOf(journal),
            BackupRecordJson.journalEntriesFrom(BackupRecordJson.journalEntriesToJson(listOf(journal)).reparsed()),
        )
        assertEquals(
            listOf(expense),
            BackupRecordJson.expenseLogsFrom(BackupRecordJson.expenseLogsToJson(listOf(expense)).reparsed()),
        )
        assertEquals(
            listOf(habit),
            BackupRecordJson.habitLogsFrom(BackupRecordJson.habitLogsToJson(listOf(habit)).reparsed()),
        )
    }

    @Test
    fun habitAmountsExceedingCountAreDropped() {
        val rows = JSONArray("""[{"habitId":1,"date":"2026-04-01","count":2,"amounts":[5]}]""")

        assertEquals(emptyList<Int>(), BackupRecordJson.habitLogsFrom(rows).single().amounts)
    }

    @Test
    fun nonPositiveExpensesAndEmptyJournalBodiesAreSkipped() {
        val expenses = JSONArray("""[{"amountMinor":0,"loggedAt":"2026-04-01"},{"amountMinor":5}]""")
        val journal = JSONArray("""[{"body":" ","entryDate":"2026-04-01"},{"body":"x"}]""")

        assertEquals(emptyList<ExpenseLog>(), BackupRecordJson.expenseLogsFrom(expenses))
        assertEquals(emptyList<JournalEntry>(), BackupRecordJson.journalEntriesFrom(journal))
    }

    @Test
    fun attachmentContentRoundTripsAndMissingFileStaysMissing() = runBlocking {
        val stored = Attachment(
            id = 1,
            displayName = "a.txt",
            relativePath = "attachments/a.txt",
            mimeType = "text/plain",
            sizeBytes = 3,
            taskId = 7,
            createdAt = 1,
            pageTexts = mapOf(0 to "abc"),
        )
        val missing = stored.copy(id = 2, relativePath = "attachments/yok.txt")
        val bytes = byteArrayOf(1, 2, 3)

        val array = BackupRecordJson.attachmentsToJson(listOf(stored, missing)) { path ->
            bytes.takeIf { path == stored.relativePath }
        }
        val (first, second) = BackupRecordJson.attachmentsFrom(array.reparsed())

        assertEquals(stored, first.attachment)
        assertArrayEquals(bytes, first.contentBytes)
        assertEquals(missing, second.attachment)
        assertNull(second.contentBytes)
    }

    @Test
    fun snapshotDropsLinksToUnknownNotebooksAndCountsRecords() {
        val root = JSONObject(
            """{"version":1,"exportedAt":50,
                "categories":[{"id":1,"name":"Ev","color":1}],
                "tasks":[{"id":1,"title":"Not","categoryId":1,"kind":"NOTE","notebookId":99}]}""",
        )

        val snapshot = BackupManager.BackupSnapshot(root)

        assertNull(snapshot.tasks.single().notebookId)
        assertEquals(1, snapshot.preview.taskCount)
        assertEquals(1, snapshot.preview.otherRecordCount)
        assertEquals(50L, snapshot.preview.exportedAtEpochMillis)
    }

    @Test(expected = IllegalArgumentException::class)
    fun snapshotRejectsNewerVersion() {
        BackupManager.BackupSnapshot(JSONObject("""{"version":100000,"categories":[],"tasks":[]}"""))
    }
}
