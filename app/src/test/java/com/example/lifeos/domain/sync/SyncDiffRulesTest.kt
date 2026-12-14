package com.example.lifeos.domain.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncDiffRulesTest {
    @Test
    fun equalCountsStillSurfaceChangedTitlesAndOneSidedRecords() {
        val local = listOf(
            SyncRecordRef(1, "Market"),
            SyncRecordRef(2, "Sadece yerel"),
        )
        val remote = listOf(
            SyncRecordRef(1, "Alışveriş"),
            SyncRecordRef(3, "Sadece uzak"),
        )

        val diffs = SyncDiffRules.diff(SyncDiffKind.TASK, local, remote)

        assertEquals(3, diffs.size)
        assertEquals(
            SyncDiffEntry.ChangedTitle(
                kind = SyncDiffKind.TASK,
                id = 1,
                localTitle = "Market",
                remoteTitle = "Alışveriş",
            ),
            diffs[0],
        )
        assertEquals(
            SyncDiffEntry.LocalOnly(SyncDiffKind.TASK, 2, "Sadece yerel"),
            diffs[1],
        )
        assertEquals(
            SyncDiffEntry.RemoteOnly(SyncDiffKind.TASK, 3, "Sadece uzak"),
            diffs[2],
        )
    }

    @Test
    fun identicalRecordsProduceNoDiffs() {
        val records = listOf(SyncRecordRef(10, "Aynı"))
        assertTrue(SyncDiffRules.diff(SyncDiffKind.PERSON, records, records).isEmpty())
    }

    @Test
    fun combineOrdersByKindThenDiffType() {
        val combined = SyncDiffRules.combine(
            listOf(SyncDiffEntry.RemoteOnly(SyncDiffKind.PERSON, 2, "Ali")),
            listOf(SyncDiffEntry.ChangedTitle(SyncDiffKind.TASK, 1, "Eski", "Yeni")),
        )
        assertEquals(SyncDiffKind.TASK, combined[0].kind)
        assertEquals(SyncDiffKind.PERSON, combined[1].kind)
    }
}
