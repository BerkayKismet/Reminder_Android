package com.example.lifeos.data.preferences

import androidx.test.core.app.ApplicationProvider
import com.example.lifeos.domain.model.MoreTool
import com.example.lifeos.domain.model.SyncCarrier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserPreferencesRepositoryTest {
    private val repository = DefaultUserPreferencesRepository(ApplicationProvider.getApplicationContext())

    private suspend fun current() = repository.preferencesFlow.first()

    @Test
    fun valuesAreNormalizedOnWrite() = runBlocking {
        repository.setSnoozeMinutes(0)
        repository.setWebDavUrl("  https://ornek.test/dav  ")
        repository.setSyncCarrier(SyncCarrier.WEBDAV)
        repository.setMoreFavorites(MoreTool.entries + MoreTool.entries)

        assertEquals(1, current().snoozeMinutes)
        assertEquals("https://ornek.test/dav", current().webDavUrl)
        assertEquals(SyncCarrier.WEBDAV, current().syncCarrier)
        assertEquals(MoreTool.entries.take(MoreTool.MAX_FAVORITES), current().moreFavorites)

        repository.setWebDavUrl(" ")
        assertNull(current().webDavUrl)
    }

    @Test
    fun syncCheckpointAndSelectionsCanBeAddedAndRemoved() = runBlocking {
        repository.recordSyncCheckpoint("abc", 42)
        repository.setHomeLocation(41.0, 29.0)
        repository.setDailyDigestCategorySelected(7, true)

        assertEquals("abc", repository.readSyncCheckpoint())
        assertEquals(42L, current().lastG1SyncAtEpochMillis)
        assertEquals(41.0, current().homeLatitude)
        assertEquals(setOf(7L), current().dailyDigestCategoryIds)

        repository.clearHomeLocation()
        repository.setDailyDigestCategorySelected(7, false)

        assertNull(current().homeLatitude)
        assertEquals(emptySet<Long>(), current().dailyDigestCategoryIds)
    }
}
