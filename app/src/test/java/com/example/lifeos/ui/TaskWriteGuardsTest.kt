package com.example.lifeos.ui

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class TaskWriteGuardsTest {
    @Test
    fun successfulWriteKeepsItsOutcome() = runBlocking {
        val outcome = TaskWriteOutcome(closeEditor = true)

        assertEquals(outcome, guardTaskWrite { outcome })
    }

    @Test
    fun failedWriteReportsErrorAndRefreshesDerivedState() = runBlocking {
        val outcome = guardTaskWrite { error("disk dolu") }

        assertEquals(
            TaskWriteOutcome(
                message = TaskUserMessage.TaskUpdateFailed,
                reloadDates = true,
                refreshStats = true,
                refreshWidget = true,
                syncGeofences = true,
            ),
            outcome,
        )
    }

    @Test
    fun cancellationIsNotSwallowed() {
        assertThrows(CancellationException::class.java) {
            runBlocking { guardTaskWrite { throw CancellationException("iptal") } }
        }
        assertThrows(CancellationException::class.java) {
            runCatchingCancellable { throw CancellationException("iptal") }
        }
    }

    @Test
    fun userMessageCenterKeepsLatestMessageUntilConsumed() {
        val center = UserMessageCenter()

        center.show(TaskUserMessage.TaskUpdateFailed)
        center.show(TaskUserMessage.TaskDeleted(2))
        assertEquals(TaskUserMessage.TaskDeleted(2), center.message.value)

        center.consume()
        assertNull(center.message.value)
    }
}
