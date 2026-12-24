package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupCatalogJson
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonCommitmentKind
import com.example.lifeos.domain.model.PersonContact
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupPersonHistoryTest {
    @Test
    fun historyAndReturnedLoanSurviveBackupAndRoomMapping() {
        val date = LocalDate.of(2026, 4, 12)
        val person = Person(id = 4, displayName = "Ada", contactHistory = listOf(PersonContact("call", date, "Telefon")))
        val loan = Task(
            id = 8,
            title = "Kitap",
            categoryId = 1,
            personId = person.id,
            date = date,
            personCommitment = PersonCommitmentKind.LENT,
            kind = LifeItemKind.REMINDER,
            isCompleted = true,
        )
        val peopleJson = JSONArray(BackupCatalogJson.peopleToJson(listOf(person)).toString())
        val tasksJson = JSONArray(BackupTaskJson.tasksToJson(listOf(loan)).toString())
        val restoredPerson = BackupCatalogJson.peopleFrom(peopleJson).single().toEntity().toDomain()
        val restoredLoan = BackupTaskJson.tasksFrom(tasksJson).single().toEntity().toDomain()
        assertEquals(person.contactHistory, restoredPerson.contactHistory)
        assertEquals(loan.personCommitment, restoredLoan.personCommitment)
        assertEquals(restoredPerson.id, restoredLoan.personId)
        assertEquals(date, restoredLoan.date)
        assertTrue(restoredLoan.isCompleted)
    }

    @Test
    fun oldBackupPreservesLastContactAndOrdinaryTask() {
        val peopleJson = JSONArray("""[{"id":4,"displayName":"Ada","lastContactAt":"2026-04-12"}]""")
        val tasksJson = JSONArray("""[{"id":8,"title":"Kitap","categoryId":1,"personId":4}]""")
        val person = BackupCatalogJson.peopleFrom(peopleJson).single().toEntity().toDomain()
        val task = BackupTaskJson.tasksFrom(tasksJson).single().toEntity().toDomain()
        assertEquals(LocalDate.of(2026, 4, 12), person.latestContactDate)
        assertTrue(person.contactHistory.isEmpty())
        assertNull(task.personCommitment)
    }
}
