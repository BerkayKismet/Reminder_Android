package com.example.lifeos.domain.backup

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectMilestone
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRecoveryPlannerTest {
    private val day = LocalDate.of(2026, 5, 4)
    private val home = Category(id = 1, name = "Ev", color = 1)
    private val move = Project(
        id = 5,
        title = "Taşınma",
        categoryId = 1,
        createdAt = 50,
        milestones = listOf(ProjectMilestone("m", "Anahtar", day, listOf(10, 11, 99))),
    )
    private val boxes = task(10, "Kutular", projectId = 5)
    private val truck = task(11, "Kamyon", projectId = 5, blockedByTaskId = 10)
    private val backup = RecoveryData(
        categories = listOf(home),
        projects = listOf(move),
        tasks = listOf(boxes, truck, task(12, "İlgisiz")),
        attachments = listOf(
            file("plan.pdf", projectId = 5),
            file("kutu.jpg", taskId = 10),
            file("ilgisiz.jpg", taskId = 12),
            file("bozuk.jpg", taskId = 11).copy(hasContent = false),
        ),
    )
    private val moveKey = RecoveryRecordKey(RecoveryRecordKind.PROJECT, 5)

    @Test
    fun deletedProjectReturnsWithItsTasksAndReadableAttachments() {
        val local = RecoveryData(categories = listOf(home))

        val preview = BackupRecoveryPlanner.preview(backup, local, setOf(moveKey))
        val plan = plan(local, moveKey)

        assertTrue(preview.conflicts.isEmpty())
        assertEquals(RecoveryOutcome(3, 2, 1), plan.outcome)
        assertEquals(listOf(5L), plan.projects.map { it.id })
        assertEquals(listOf(10L, 11L), plan.projects.single().milestones.single().taskIds)
        assertEquals(listOf(10L, 11L), plan.tasks.map { it.id })
        assertEquals(10L, plan.tasks.last().blockedByTaskId)
        assertEquals(listOf(0, 1), plan.attachments.map { it.sourceIndex })
        assertTrue(plan.categories.isEmpty())
    }

    @Test
    fun copyUsesNewIdsAndKeepsLinksInsideTheCopy() {
        val local = RecoveryData(
            categories = listOf(home),
            projects = listOf(move.copy(title = "Taşınma (yeni)")),
            tasks = listOf(boxes, truck),
        )

        val preview = BackupRecoveryPlanner.preview(backup, local, setOf(moveKey))
        val plan = plan(local, moveKey)

        assertEquals(listOf("Taşınma (yeni)", "Kutular", "Kamyon"), preview.conflicts.map { it.existingTitle })
        val project = plan.projects.single()
        assertNotEquals(5L, project.id)
        val used = (local.tasks + backup.tasks).map { it.id }
        assertTrue(plan.tasks.none { it.id in used })
        assertTrue(plan.tasks.all { it.projectId == project.id })
        assertEquals(plan.tasks.first().id, plan.tasks.last().blockedByTaskId)
        assertEquals(plan.tasks.map { it.id }, project.milestones.single().taskIds)
        assertEquals(project.id, plan.attachments.first().attachment.projectId)
        assertEquals(plan.tasks.first().id, plan.attachments.last().attachment.taskId)
    }

    @Test
    fun keepExistingAddsOnlyMissingTasksToTheSameProject() {
        val local = RecoveryData(
            categories = listOf(home),
            projects = listOf(move),
            tasks = listOf(boxes.copy(title = "Elle düzenlendi")),
        )

        val plan = plan(local, moveKey, RecoveryConflictPolicy.KEEP_EXISTING)

        assertTrue(plan.projects.isEmpty())
        assertEquals(listOf(11L), plan.tasks.map { it.id })
        assertEquals(5L, plan.tasks.single().projectId)
        assertEquals(10L, plan.tasks.single().blockedByTaskId)
        assertTrue(plan.attachments.isEmpty())
    }

    @Test
    fun keepExistingWithNothingMissingAddsNothing() {
        val local = RecoveryData(categories = listOf(home), projects = listOf(move), tasks = listOf(boxes, truck))

        val plan = plan(local, moveKey, RecoveryConflictPolicy.KEEP_EXISTING)

        assertEquals(RecoveryOutcome(0, 0, 0), plan.outcome)
    }

    @Test
    fun reusedIdIsNotTreatedAsTheSameLinkedRecord() {
        val local = RecoveryData(
            categories = listOf(home),
            projects = listOf(Project(id = 5, title = "Bahçe", categoryId = 1, createdAt = 900)),
        )

        val recovered = plan(local, RecoveryRecordKey(RecoveryRecordKind.ITEM, 11)).tasks.single()

        assertNull(recovered.projectId)
        assertNull(recovered.blockedByTaskId)
    }

    @Test
    fun missingCategoryIsMatchedByNameOrAdded() {
        val key = RecoveryRecordKey(RecoveryRecordKind.ITEM, 12)
        val renamedId = plan(RecoveryData(categories = listOf(home.copy(id = 7))), key)
        assertEquals(7L, renamedId.tasks.single().categoryId)
        assertTrue(renamedId.categories.isEmpty())

        val occupied = plan(RecoveryData(categories = listOf(Category(1, "İş", 2))), key)
        assertEquals("Ev", occupied.categories.single().name)
        assertNotEquals(1L, occupied.categories.single().id)
        assertEquals(occupied.categories.single().id, occupied.tasks.single().categoryId)
    }

    @Test
    fun repeatingSeriesIsCopiedAsAWholeWithItsSkippedDays() {
        val series = listOf(
            repeating(20, day),
            repeating(21, day.plusDays(1)).copy(isSkipped = true),
            repeating(22, day.plusDays(2)),
        )
        val source = RecoveryData(categories = listOf(home), tasks = series)
        assertEquals(listOf(20L), BackupRecoveryPlanner.records(source).map { it.key.id })
        val local = RecoveryData(categories = listOf(home), tasks = listOf(series[2]))
        val selection = setOf(RecoveryRecordKey(RecoveryRecordKind.ITEM, 20))

        val copy = BackupRecoveryPlanner.plan(source, local, selection, RecoveryConflictPolicy.CREATE_COPY)

        assertEquals(3, copy.tasks.size)
        assertTrue(copy.tasks.none { it.id in 20L..22L })
        assertEquals(setOf(copy.tasks.first().id), copy.tasks.map { it.seriesId }.toSet())
        assertEquals(1, copy.outcome.recordCount)
    }

    @Test
    fun keepExistingDoesNotDuplicateARegeneratedOccurrence() {
        val source = RecoveryData(
            categories = listOf(home),
            tasks = listOf(repeating(20, day), repeating(21, day.plusDays(1)), repeating(22, day.plusDays(2))),
        )
        val local = RecoveryData(
            categories = listOf(home),
            tasks = listOf(repeating(20, day), repeating(40, day.plusDays(1))),
        )

        val plan = BackupRecoveryPlanner.plan(
            source,
            local,
            setOf(RecoveryRecordKey(RecoveryRecordKind.ITEM, 20)),
            RecoveryConflictPolicy.KEEP_EXISTING,
        )

        assertEquals(listOf(22L), plan.tasks.map { it.id })
        assertEquals(20L, plan.tasks.single().seriesId)
    }

    @Test
    fun occurrenceWithoutItsSeriesSourceBecomesASingleRecord() {
        val source = RecoveryData(categories = listOf(home), tasks = listOf(repeating(21, day)))

        val task = BackupRecoveryPlanner.plan(
            source,
            RecoveryData(categories = listOf(home)),
            setOf(RecoveryRecordKey(RecoveryRecordKind.ITEM, 21)),
            RecoveryConflictPolicy.CREATE_COPY,
        ).tasks.single()

        assertNull(task.seriesId)
        assertFalse(task.isRepeating)
        assertEquals(RepeatType.NONE, task.repeatType)
    }

    @Test
    fun stalePrerequisiteOnTheDeviceCannotCreateACycle() {
        val local = RecoveryData(
            categories = listOf(home),
            tasks = listOf(boxes.copy(additionalPrerequisiteIds = listOf(11))),
        )

        val recovered = plan(local, RecoveryRecordKey(RecoveryRecordKind.ITEM, 11)).tasks.single()

        assertNull(recovered.blockedByTaskId)
    }

    @Test
    fun recoveredRecordsDropSharingAndDuplicateExternalKeys() {
        val source = RecoveryData(
            categories = listOf(home),
            tasks = listOf(task(30, "Süt").copy(sharedListId = 4, icsEventKey = "e1")),
            people = listOf(Person(id = 3, displayName = "Ada", contactsLookupKey = "k", importBatchId = "b")),
        )
        val local = RecoveryData(
            categories = listOf(home),
            tasks = listOf(task(31, "Toplantı").copy(icsEventKey = "e1")),
            people = listOf(Person(id = 9, displayName = "Ada", contactsLookupKey = "k")),
        )

        val plan = BackupRecoveryPlanner.plan(
            source,
            local,
            setOf(RecoveryRecordKey(RecoveryRecordKind.ITEM, 30), RecoveryRecordKey(RecoveryRecordKind.PERSON, 3)),
            RecoveryConflictPolicy.CREATE_COPY,
        )

        assertNull(plan.tasks.single().sharedListId)
        assertNull(plan.tasks.single().icsEventKey)
        assertNull(plan.people.single().contactsLookupKey)
        assertNull(plan.people.single().importBatchId)
    }

    @Test
    fun habitHistoryNoteLinksAndBoxLabelFollowTheRecoveredRecords() {
        val source = RecoveryData(
            categories = listOf(home),
            tasks = listOf(
                task(30, "Su").copy(kind = LifeItemKind.HABIT),
                task(31, "Garanti notu").copy(kind = LifeItemKind.NOTE),
            ),
            assets = listOf(Asset(id = 6, displayName = "Matkap", boxName = "Aletler", boxLabelId = "etiket")),
            habitLogs = listOf(HabitCompletion(id = 1, habitId = 30, date = day, count = 4)),
            noteLinks = listOf(
                NoteLink(31, NoteLinkKind.ASSET, 6),
                NoteLink(31, NoteLinkKind.PROJECT, 77),
            ),
        )
        val local = RecoveryData(categories = listOf(home), tasks = listOf(task(30, "Başka", createdAt = 1)))
        val selection = setOf(
            RecoveryRecordKey(RecoveryRecordKind.ITEM, 30),
            RecoveryRecordKey(RecoveryRecordKind.ITEM, 31),
            RecoveryRecordKey(RecoveryRecordKind.ASSET, 6),
        )

        val plan = BackupRecoveryPlanner.plan(source, local, selection, RecoveryConflictPolicy.CREATE_COPY)

        assertEquals(plan.tasks.first().id, plan.habitLogs.single().habitId)
        assertEquals(4, plan.habitLogs.single().count)
        assertEquals(listOf(NoteLink(31, NoteLinkKind.ASSET, 6)), plan.noteLinks)
        assertEquals("etiket", plan.assets.single().boxLabelId)
    }

    private fun plan(
        local: RecoveryData,
        key: RecoveryRecordKey,
        policy: RecoveryConflictPolicy = RecoveryConflictPolicy.CREATE_COPY,
    ) = BackupRecoveryPlanner.plan(backup, local, setOf(key), policy)

    private fun task(
        id: Long,
        title: String,
        projectId: Long? = null,
        blockedByTaskId: Long? = null,
        createdAt: Long = id * 10,
    ) = Task(
        id = id,
        title = title,
        categoryId = 1,
        projectId = projectId,
        blockedByTaskId = blockedByTaskId,
        createdAt = createdAt,
    )

    private fun repeating(id: Long, date: LocalDate) = task(id, "Çiçek sula").copy(
        date = date,
        seriesId = 20,
        isRepeating = true,
        repeatType = RepeatType.DAILY,
        repeatInterval = 1,
    )

    private fun file(name: String, taskId: Long? = null, projectId: Long? = null) = RecoveryAttachment(
        Attachment(
            displayName = name,
            relativePath = "attachments/$name",
            mimeType = "image/jpeg",
            taskId = taskId,
            projectId = projectId,
        ),
        hasContent = true,
    )
}
