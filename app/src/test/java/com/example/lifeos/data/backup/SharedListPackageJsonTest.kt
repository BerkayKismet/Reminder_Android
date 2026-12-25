package com.example.lifeos.data.backup

import com.example.lifeos.data.mapper.SharedCompletionJson
import com.example.lifeos.data.mapper.SharedListRevisionJson
import com.example.lifeos.data.mapper.SharedTaskAssignmentJson
import com.example.lifeos.domain.model.SharedCompletion
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.SharedListRevision
import com.example.lifeos.domain.model.SharedListTrackedRow
import com.example.lifeos.domain.model.SharedTaskAssignment
import com.example.lifeos.domain.model.ShoppingItem
import com.example.lifeos.domain.model.newSharedListId
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** `android.util.JsonReader` kullanan okuyucular; dışarıdan gelen dosya sıkı doğrulanır. */
@RunWith(RobolectricTestRunner::class)
class SharedListPackageJsonTest {
    private val monday = LocalDate.of(2026, 5, 4)
    private val row = SharedListPackage.Row(
        title = "Süt",
        isCompleted = true,
        assignment = SharedTaskAssignment(listOf("Ayşe", "Can"), monday),
        shoppingItem = ShoppingItem(BigDecimal("2"), "lt", "Süt ürünü"),
        completion = SharedCompletion(100, "Can"),
    )
    private val revision = SharedListRevision(newSharedListId(), newSharedListId(), emptySet(), row)
    private val deleted = SharedListRevision(newSharedListId(), newSharedListId(), setOf(newSharedListId()), null)

    private fun decode(json: String) = SharedListPackageJson.decode(json.toByteArray())

    @Test
    fun plainPackageRoundTrips() {
        val snapshot = SharedListPackage(
            newSharedListId(), "Market", listOf(SharedListPackage.Row("Ekmek", false)),
        )

        assertEquals(snapshot, SharedListPackageJson.decode(SharedListPackageJson.encode(snapshot)))
    }

    @Test
    fun revisionPackageKeepsAssignmentShoppingCompletionAndDeletions() {
        val snapshot = SharedListPackage(newSharedListId(), "Market", listOf(row), listOf(revision, deleted))

        assertEquals(snapshot, SharedListPackageJson.decode(SharedListPackageJson.encode(snapshot)))
    }

    @Test
    fun unknownFieldsVersionsAndTrailingContentAreRejected() {
        val valid = SharedListPackageJson.encode(
            SharedListPackage(newSharedListId(), "Market", emptyList()),
        ).decodeToString()

        listOf(
            valid.replaceFirst("{", "{\"extra\":1,"),
            valid.replace("\"version\":1", "\"version\":99"),
            "$valid{}",
        ).forEach { broken ->
            assertThrows(broken, Exception::class.java) { decode(broken) }
        }
    }

    @Test
    fun trackedRowsRoundTripAndRejectDuplicateTaskIds() {
        val rows = listOf(SharedListTrackedRow(5, revision), SharedListTrackedRow(null, deleted))

        assertEquals(rows, SharedListRevisionJson.decodeTracked(SharedListRevisionJson.encodeTracked(rows)))
        assertThrows(IllegalArgumentException::class.java) {
            SharedListRevisionJson.decodeTracked(
                SharedListRevisionJson.encodeTracked(
                    listOf(SharedListTrackedRow(5, revision), SharedListTrackedRow(5, deleted)),
                ),
            )
        }
    }

    @Test
    fun assignmentAndCompletionDecodeStrictly() {
        val assignment = row.assignment!!
        val completion = row.completion!!

        assertEquals(assignment, SharedTaskAssignmentJson.decode(SharedTaskAssignmentJson.encode(assignment).toString()))
        assertEquals(completion, SharedCompletionJson.decode(SharedCompletionJson.encode(completion).toString()))
        assertThrows(IllegalStateException::class.java) {
            SharedCompletionJson.decode("""{"at":1,"x":2}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            SharedCompletionJson.decode("""{"at":"1"}""")
        }
    }
}
