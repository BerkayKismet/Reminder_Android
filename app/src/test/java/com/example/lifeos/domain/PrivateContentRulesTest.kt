package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrivateContentRulesTest {

    private val privateTask = task(isPrivate = true, title = "Gizli randevu", description = "Detay")
    private val publicTask = task(isPrivate = false, title = "Market", description = "Süt")

    @Test
    fun hidesPrivateFromExternalSurfaces() {
        assertTrue(PrivateContentRules.shouldHideFromExternalSurfaces(isPrivate = true))
        assertFalse(PrivateContentRules.shouldHideFromExternalSurfaces(isPrivate = false))
        assertFalse(PrivateContentRules.visibleInWidget(privateTask))
        assertTrue(PrivateContentRules.visibleInWidget(publicTask))
    }

    @Test
    fun redactsNotificationCopyForPrivateTasks() {
        assertEquals(
            "Özel hatırlatma",
            PrivateContentRules.externalTitle(privateTask, "Özel hatırlatma"),
        )
        assertEquals("", PrivateContentRules.externalDescription(privateTask))
        assertEquals(
            "Market",
            PrivateContentRules.externalTitle(publicTask, "Özel hatırlatma"),
        )
        assertEquals("Süt", PrivateContentRules.externalDescription(publicTask))
    }

    @Test
    fun digestUsesPlaceholderForPrivateLines() {
        assertEquals(
            "Özel kayıt",
            PrivateContentRules.digestLine("Gizli", isPrivate = true, "Özel kayıt"),
        )
        assertEquals(
            "Açık",
            PrivateContentRules.digestLine("Açık", isPrivate = false, "Özel kayıt"),
        )
    }

    @Test
    fun unlockRequiredOnlyWhenAppLockAndPrivate() {
        assertTrue(
            PrivateContentRules.requiresUnlockToOpen(
                isPrivate = true,
                appLockEnabled = true,
            ),
        )
        assertFalse(
            PrivateContentRules.requiresUnlockToOpen(
                isPrivate = true,
                appLockEnabled = false,
            ),
        )
        assertFalse(
            PrivateContentRules.requiresUnlockToOpen(
                isPrivate = false,
                appLockEnabled = true,
            ),
        )
    }

    @Test
    fun securesWindowWhenLockedOrPrivateVisible() {
        assertTrue(
            PrivateContentRules.shouldSecureWindow(
                unlocked = false,
                appLockEnabled = true,
                privateContentOnScreen = false,
            ),
        )
        assertTrue(
            PrivateContentRules.shouldSecureWindow(
                unlocked = true,
                appLockEnabled = false,
                privateContentOnScreen = true,
            ),
        )
        assertFalse(
            PrivateContentRules.shouldSecureWindow(
                unlocked = true,
                appLockEnabled = true,
                privateContentOnScreen = false,
            ),
        )
    }

    private fun task(
        isPrivate: Boolean,
        title: String,
        description: String,
    ) = Task(
        id = 1L,
        title = title,
        description = description,
        date = LocalDate.of(2026, 3, 14),
        categoryId = 1L,
        kind = LifeItemKind.TASK,
        isPrivate = isPrivate,
    )
}
