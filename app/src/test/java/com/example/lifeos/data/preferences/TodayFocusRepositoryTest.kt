package com.example.lifeos.data.preferences

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TodayFocusRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun dailyPinsRetainOrderAfterReopeningAndCanBeReplacedOrCleared() = runBlocking {
        val path = folder.root.resolve("focus.preferences_pb").toOkioPath()
        val today = LocalDate.of(2026, 12, 22)

        suspend fun withRepository(block: suspend (DefaultTodayFocusRepository) -> Unit) {
            val job = Job()
            try {
                val storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer, producePath = { path })
                val store = PreferenceDataStoreFactory.create(
                    storage = storage,
                    scope = CoroutineScope(Dispatchers.IO + job),
                )
                block(DefaultTodayFocusRepository(store))
            } finally {
                job.cancelAndJoin()
            }
        }

        withRepository { repository ->
            assertEquals(emptyList<Long>(), repository.observePinnedIds(today).first())
            repository.savePinnedIds(today, listOf(3, 1, 3, 2, 4))
        }
        withRepository { repository ->
            assertEquals(listOf(3L, 1L, 2L), repository.observePinnedIds(today).first())
            assertEquals(emptyList<Long>(), repository.observePinnedIds(today.plusDays(1)).first())
            repository.savePinnedIds(today, listOf(4, 1))
            assertEquals(listOf(4L, 1L), repository.observePinnedIds(today).first())
            repository.savePinnedIds(today, emptyList())
            assertEquals(emptyList<Long>(), repository.observePinnedIds(today).first())
        }
    }
}
