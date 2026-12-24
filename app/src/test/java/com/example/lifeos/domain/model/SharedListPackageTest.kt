package com.example.lifeos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SharedListPackageTest {
    private val list = SharedList(id = 4L, displayName = "Alışveriş", inviteCode = "NOTEXPRT")
    private val task = Task(id = 1L, title = "Ekmek", categoryId = 1L, sharedListId = list.id)

    @Test
    fun snapshotIncludesOnlyVisibleSelectedListRowsInOrder() {
        val snapshot = SharedListPackage.fromList(
            list,
            listOf(
                task.copy(manualOrder = 2, description = "Yerel açıklama", personId = 8L),
                task.copy(id = 2L, title = "Süt", isCompleted = true),
                task.copy(sharedListId = 99L, title = "Başka liste"),
                task.copy(sharedListId = null, title = "Kişisel görev"),
                task.copy(isPrivate = true, title = "Özel görev"),
                task.copy(kind = LifeItemKind.NOTE, title = "Not"),
                task.copy(isArchived = true),
                task.copy(isSkipped = true),
                task.copy(deletedAt = 10L),
            ),
        )

        assertEquals("Alışveriş", snapshot.displayName)
        assertEquals(
            listOf(SharedListPackage.Row("Süt", true), SharedListPackage.Row("Ekmek", false)),
            snapshot.rows,
        )
    }

    @Test
    fun rejectsArchivedList() {
        assertThrows(IllegalArgumentException::class.java) {
            SharedListPackage.fromList(list.copy(isArchived = true), listOf(task))
        }
    }

    @Test
    fun rejectsInvalidPackageIdAndBlankRows() {
        assertThrows(IllegalArgumentException::class.java) {
            SharedListPackage("not-a-package", list.displayName, emptyList())
        }
        assertThrows(IllegalArgumentException::class.java) {
            SharedListPackage.fromList(list, listOf(task.copy(title = " ")))
        }
    }
}
