package com.example.lifeos.ui.journal

import java.time.LocalDate

sealed interface JournalUserAction {
    data object Show : JournalUserAction
    data object Hide : JournalUserAction
    data class Upsert(
        val body: String,
        val entryDate: LocalDate = LocalDate.now(),
        val id: Long = 0,
    ) : JournalUserAction
}
