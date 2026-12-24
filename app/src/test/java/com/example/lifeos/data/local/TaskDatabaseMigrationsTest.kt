package com.example.lifeos.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskDatabaseMigrationsTest {

    @Test
    fun migrationsRunWithoutGapsFrom11ToCurrentVersion() {
        val expected = (11 until TaskDatabase.VERSION).map { it to it + 1 }
        val actual = TaskDatabase.MIGRATIONS.map { it.startVersion to it.endVersion }

        assertEquals(expected, actual)
    }
}
