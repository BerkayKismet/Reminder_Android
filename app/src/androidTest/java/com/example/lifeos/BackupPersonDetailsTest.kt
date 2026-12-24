package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupCatalogJson
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonSpecialDay
import com.example.lifeos.domain.model.PersonSpecialDayKind
import com.example.lifeos.domain.model.PrivateGiftIdea
import com.example.lifeos.domain.model.annualSpecialDays
import java.time.LocalDate
import java.time.MonthDay
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupPersonDetailsTest {
    @Test
    fun specialDaysAndPrivateGiftsSurviveBackupAndRoomMapping() {
        val person = Person(
            id = 4,
            displayName = "Ada",
            specialDays = listOf(
                PersonSpecialDay(PersonSpecialDayKind.BIRTHDAY, MonthDay.of(12, 25)),
                PersonSpecialDay(PersonSpecialDayKind.ANNIVERSARY, MonthDay.of(5, 10), 2022),
            ),
            privateGiftIdeas = listOf(PrivateGiftIdea("Kitap", "250.50".toBigDecimal(), purchased = true)),
        )
        val backup = BackupCatalogJson.peopleToJson(listOf(person))
        val restored = BackupCatalogJson.peopleFrom(JSONArray(backup.toString())).single()
        assertEquals(person, restored.toEntity().toDomain())
    }

    @Test
    fun oldBackupKeepsBirthdayAndStartsWithNoGifts() {
        val backup = JSONArray("""[{"id":4,"displayName":"Ada","birthday":"1990-05-10"}]""")
        val restored = BackupCatalogJson.peopleFrom(backup).single().toEntity().toDomain()
        assertEquals(LocalDate.of(1990, 5, 10), restored.birthday)
        assertEquals(LocalDate.of(2027, 5, 10), restored.annualSpecialDays().single().dateIn(2027))
        assertTrue(restored.privateGiftIdeas.isEmpty())
    }
}
