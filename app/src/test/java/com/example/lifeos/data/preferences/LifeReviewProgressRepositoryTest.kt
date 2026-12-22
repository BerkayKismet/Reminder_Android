package com.example.lifeos.data.preferences

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LifeReviewProgressRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun reviewProgressSurvivesReopeningAndCanBeCleared() = runBlocking {
        val path = folder.root.resolve("review.preferences_pb").toOkioPath()

        suspend fun withRepository(block: suspend (DefaultLifeReviewProgressRepository) -> Unit) {
            val job = Job()
            val scope = CoroutineScope(Dispatchers.IO + job)
            try {
                // The Android FileStorage uses framework file moves that are unavailable in host tests.
                val storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer, producePath = { path })
                val store = PreferenceDataStoreFactory.create(storage = storage, scope = scope)
                block(DefaultLifeReviewProgressRepository(store))
            } finally {
                job.cancelAndJoin()
            }
        }

        withRepository { repository ->
            assertEquals(emptySet<String>(), repository.reviewedKeys())
            repository.markReviewed("project:1")
            repository.markReviewed("task:1")
            repository.markReviewed("project:1")
        }

        withRepository { repository ->
            assertEquals(setOf("project:1", "task:1"), repository.reviewedKeys())
            repository.clear()
        }

        withRepository { repository ->
            assertEquals(emptySet<String>(), repository.reviewedKeys())
        }
    }
}
