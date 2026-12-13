package com.example.lifeos.domain.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class SyncRemoteJsonCountsTest {

    @Test
    fun countsTopLevelArrays() {
        val json = """
            {
              "tasks": [{}, {}, {}],
              "people": [{}, {}],
              "sharedLists": [],
              "categories": [{"name":"a"}, {"name":"b"}, {"name":"c"}, {"name":"d"}]
            }
        """.trimIndent()

        assertEquals(3, SyncRemoteJsonCounts.arrayLength(json, "tasks"))
        assertEquals(2, SyncRemoteJsonCounts.arrayLength(json, "people"))
        assertEquals(0, SyncRemoteJsonCounts.arrayLength(json, "sharedLists"))
        assertEquals(4, SyncRemoteJsonCounts.arrayLength(json, "categories"))
    }

    @Test
    fun returnsZeroForMissingOrInvalidJson() {
        assertEquals(0, SyncRemoteJsonCounts.arrayLength("not-json", "tasks"))
        assertEquals(0, SyncRemoteJsonCounts.arrayLength("{\"tasks\":}", "tasks"))
    }
}
