package com.example.lifeos.ui.journal

import java.time.LocalDate

sealed interface JournalUserAction {
    data object Show : JournalUserAction
    data object Hide : JournalUserAction
    data object OpenArchive : JournalUserAction
    data class OpenDate(val date: LocalDate) : JournalUserAction
    data class BodyChanged(val body: String) : JournalUserAction
    data object EditTemplate : JournalUserAction
    data object CloseTemplate : JournalUserAction
    data object UseTemplate : JournalUserAction
    data object Save : JournalUserAction
    data class SaveTemplate(val questions: String) : JournalUserAction
}
