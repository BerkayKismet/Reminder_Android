package com.example.lifeos.ui.journal

import java.time.LocalDate

sealed interface JournalUserAction {
    data object Show : JournalUserAction
    data object Hide : JournalUserAction
    data class BodyChanged(val body: String) : JournalUserAction
    data class Prepare(
        val entryId: Long,
        val entryDate: LocalDate,
        val savedBody: String,
    ) : JournalUserAction
    data class Upsert(
        val body: String,
        val entryDate: LocalDate = LocalDate.now(),
        val id: Long = 0,
    ) : JournalUserAction
}
