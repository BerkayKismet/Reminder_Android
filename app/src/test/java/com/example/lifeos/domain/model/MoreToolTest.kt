package com.example.lifeos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MoreToolTest {
    @Test
    fun missingPreferenceUsesDefaultsAndEmptyPreferenceStaysEmpty() {
        assertEquals(MoreTool.defaultFavorites, MoreTool.decodeFavorites(null))
        assertEquals(emptyList<MoreTool>(), MoreTool.decodeFavorites(""))
    }

    @Test
    fun savedFavoritesRetainOrderAndIgnoreExtraOrUnknownEntries() {
        assertEquals(
            listOf(MoreTool.PLACES, MoreTool.ASSETS, MoreTool.BACKUP),
            MoreTool.decodeFavorites("PLACES,UNKNOWN,PLACES,ASSETS,BACKUP,PEOPLE"),
        )
    }
}
