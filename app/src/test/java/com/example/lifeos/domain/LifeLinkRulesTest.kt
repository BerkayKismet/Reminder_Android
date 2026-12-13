package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeLinkRulesTest {

    @Test
    fun taskEventReminderCanLinkToPersonAndAsset() {
        listOf(LifeItemKind.TASK, LifeItemKind.EVENT, LifeItemKind.REMINDER).forEach { kind ->
            assertTrue(LifeLinkRules.canLinkToPerson(kind))
            assertTrue(LifeLinkRules.canLinkToAsset(kind))
            assertTrue(LifeLinkRules.canLinkToSharedList(kind))
        }
    }

    @Test
    fun noteCanLinkSharedListButNotPersonOrAsset() {
        assertFalse(LifeLinkRules.canLinkToPerson(LifeItemKind.NOTE))
        assertFalse(LifeLinkRules.canLinkToAsset(LifeItemKind.NOTE))
        assertTrue(LifeLinkRules.canLinkToSharedList(LifeItemKind.NOTE))
    }

    @Test
    fun habitCannotLink() {
        assertFalse(LifeLinkRules.canLinkToPerson(LifeItemKind.HABIT))
        assertFalse(LifeLinkRules.canLinkToAsset(LifeItemKind.HABIT))
        assertFalse(LifeLinkRules.canLinkToSharedList(LifeItemKind.HABIT))
    }

    @Test
    fun resolveClearsLinkForDisallowedKindOrArchivedTarget() {
        assertEquals(
            7L,
            LifeLinkRules.resolvePersonId(LifeItemKind.TASK, personId = 7L),
        )
        assertNull(
            LifeLinkRules.resolvePersonId(LifeItemKind.NOTE, personId = 7L),
        )
        assertNull(
            LifeLinkRules.resolvePersonId(
                LifeItemKind.TASK,
                personId = 7L,
                personArchived = true,
            ),
        )
        assertNull(
            LifeLinkRules.resolveAssetId(LifeItemKind.HABIT, assetId = 3L),
        )
        assertEquals(
            3L,
            LifeLinkRules.resolveAssetId(LifeItemKind.REMINDER, assetId = 3L),
        )
        assertEquals(
            9L,
            LifeLinkRules.resolveSharedListId(LifeItemKind.NOTE, sharedListId = 9L),
        )
        assertNull(
            LifeLinkRules.resolveSharedListId(LifeItemKind.HABIT, sharedListId = 9L),
        )
    }
}
