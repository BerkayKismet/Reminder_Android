package com.example.lifeos.domain.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class SyncRemoteJsonRecordsTest {
    @Test
    fun extractsTaskTitlePreferringTitleOverTaskItem() {
        val json = """
            {
              "tasks": [
                {"id": 1, "title": "Doktor", "taskItem": "eski"},
                {"id": 2, "taskItem": "Yedek başlık"}
              ]
            }
        """.trimIndent()

        val records = SyncRemoteJsonRecords.records(
            plainJson = json,
            arrayKey = "tasks",
            titleKeys = listOf("title", "taskItem"),
        )

        assertEquals(
            listOf(
                SyncRecordRef(1, "Doktor"),
                SyncRecordRef(2, "Yedek başlık"),
            ),
            records,
        )
    }

    @Test
    fun unescapesQuotedTitlesAndSkipsMissingId() {
        // Regular string so \\n / \\\" become JSON escapes in the payload.
        val json = "{\"people\":[{\"displayName\":\"Adsız\"},{\"id\":7,\"displayName\":\"Ali\\n\\\"Soy\\\"\"}]}"

        val records = SyncRemoteJsonRecords.records(
            plainJson = json,
            arrayKey = "people",
            titleKeys = listOf("displayName"),
        )

        assertEquals(listOf(SyncRecordRef(7, "Ali\n\"Soy\"")), records)
    }

    @Test
    fun missingArrayYieldsEmptyList() {
        assertEquals(
            emptyList<SyncRecordRef>(),
            SyncRemoteJsonRecords.records(
                plainJson = "{}",
                arrayKey = "tasks",
                titleKeys = listOf("title"),
            ),
        )
    }
}
