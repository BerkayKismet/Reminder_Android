package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.AssetMaintenance
import com.example.lifeos.domain.model.DecisionEntry
import com.example.lifeos.domain.model.DecisionNote
import com.example.lifeos.domain.model.GoalProgressEntry
import com.example.lifeos.domain.model.MaintenanceRecord
import com.example.lifeos.domain.model.PersonContact
import com.example.lifeos.domain.model.PersonSpecialDay
import com.example.lifeos.domain.model.PersonSpecialDayKind
import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.PersonalRoutineStep
import com.example.lifeos.domain.model.PrivateGiftIdea
import com.example.lifeos.domain.model.ProjectMilestone
import com.example.lifeos.domain.model.RecordText
import com.example.lifeos.domain.model.RoutineStepOutcome
import com.example.lifeos.domain.model.ShoppingItem
import com.example.lifeos.domain.model.TextRevision
import java.math.BigDecimal
import java.time.LocalDate
import java.time.MonthDay
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** Room sütunlarında ve yedekte JSON olarak saklanan alanların gidiş-dönüş ve bozuk veri davranışı. */
class RecordJsonCodecsTest {
    private val date = LocalDate.of(2026, 3, 14)

    @Test
    fun assetMaintenanceRoundTripsAndEmptyLedgerIsNotStored() {
        val ledger = AssetMaintenance(
            records = listOf(MaintenanceRecord("a", date, "Yağ", km = 12_000, costMinor = 150_00)),
            baseDate = date,
            dueKm = 20_000,
            everyKm = 10_000,
            odometerKm = 12_500,
            openedCycle = "km:20000",
        )

        val encoded = AssetMaintenanceJson.encode(ledger)!!.toString()

        assertEquals(ledger, AssetMaintenanceJson.decode(JSONObject(encoded)))
        assertNull(AssetMaintenanceJson.encode(AssetMaintenance()))
    }

    @Test
    fun assetMaintenanceSkipsInvalidAndDuplicateRecords() {
        val json = JSONObject(
            """{"everyKm":0,"dueKm":-5,"records":[
                {"id":"a","date":"2026-03-14"},
                {"id":"a","date":"2026-03-15"},
                {"id":"","date":"2026-03-14"},
                {"id":"b","date":"yok"},
                7]}""",
        )

        val ledger = AssetMaintenanceJson.decode(json)

        assertEquals(listOf(MaintenanceRecord("a", date, "")), ledger.records)
        assertNull(ledger.everyKm)
        assertNull(ledger.dueKm)
    }

    @Test
    fun decisionNoteRoundTrips() {
        val note = DecisionNote(
            agenda = "Gündem",
            options = "A / B",
            rationale = "Maliyet",
            decisions = listOf(DecisionEntry("1", "A seçildi", "Ayşe", taskId = 4)),
            reviewDate = date,
            reviewTaskId = 9,
            creationId = "c1",
        )

        assertEquals(note, DecisionNoteJson.decode(DecisionNoteJson.encode(note)))
        assertNull(DecisionNoteJson.encode(null))
        assertNull(DecisionNoteJson.decode(null))
    }

    @Test
    fun documentPageTextsKeepOnlyValidPagesWithText() {
        val decoded = DocumentPageTextJson.decodeStored(
            """{"0":"ilk","2":"üç","-1":"eksi","x":"harf","3":"  ","4":12}""",
        )

        assertEquals(mapOf(0 to "ilk", 2 to "üç"), decoded)
        assertEquals(decoded, DocumentPageTextJson.decodeStored(DocumentPageTextJson.encodeStored(decoded)))
        assertNull(DocumentPageTextJson.encodeStored(emptyMap()))
    }

    @Test
    fun goalProgressIsSortedAndRejectsDuplicateDates() {
        val entries = listOf(GoalProgressEntry(date.plusDays(1), 2), GoalProgressEntry(date, 1))

        val decoded = GoalProgressJson.decode(GoalProgressJson.encode(entries))

        assertEquals(entries.reversed(), decoded)
        assertThrows(IllegalArgumentException::class.java) {
            GoalProgressJson.decode(GoalProgressJson.encode(listOf(entries[0], entries[0])))
        }
    }

    @Test
    fun personalRoutinesRoundTripAndRejectDuplicateIds() {
        val routine = PersonalRoutine(
            name = "Sabah",
            steps = listOf(PersonalRoutineStep("Su", 1), PersonalRoutineStep("Yürü", 10)),
            id = 3,
            progressDate = date,
            outcomes = listOf(RoutineStepOutcome.entries.first()),
        )

        val encoded = PersonalRoutineJson.encodeAll(listOf(routine)).toString()

        assertEquals(listOf(routine), PersonalRoutineJson.decodeAll(JSONArray(encoded)))
        assertThrows(IllegalArgumentException::class.java) {
            PersonalRoutineJson.decodeAll(PersonalRoutineJson.encodeAll(listOf(routine, routine)))
        }
    }

    @Test
    fun personContactsSkipInvalidAndDuplicateRows() {
        val contact = PersonContact("k1", date, "aradım")
        val array = PersonContactJson.encode(listOf(contact, contact))
            .put(JSONObject().put("id", "k2").put("date", "bozuk"))
            .put("metin")

        assertEquals(listOf(contact), PersonContactJson.decode(array))
    }

    @Test
    fun specialDaysAndGiftIdeasRoundTripAndSkipCorruptRows() {
        val day = PersonSpecialDay(PersonSpecialDayKind.BIRTHDAY, MonthDay.of(2, 29), year = 2000)
        val gift = PrivateGiftIdea("Kitap", BigDecimal("120.50"), purchased = true)

        val days = PersonDetailsJson.encodeDays(listOf(day)).put(JSONObject().put("kind", "YOK"))
        val gifts = PersonDetailsJson.encodeGifts(listOf(gift)).put(JSONObject().put("title", ""))

        assertEquals(listOf(day), PersonDetailsJson.decodeDays(JSONArray(days.toString())))
        assertEquals(listOf(gift), PersonDetailsJson.decodeGifts(JSONArray(gifts.toString())))
    }

    @Test
    fun projectMilestonesRoundTrip() {
        val milestones = listOf(ProjectMilestone("m1", "Teslim", date, listOf(1L, 2L)))

        val encoded = ProjectMilestoneJson.encode(milestones).toString()

        assertEquals(milestones, ProjectMilestoneJson.decode(JSONArray(encoded)))
    }

    @Test
    fun textRevisionsRoundTripAndSkipRowsWithoutBodyOrTime() {
        val revisions = listOf(TextRevision(RecordText("gövde", "başlık"), 5))
        val array = TextRevisionJson.encode(revisions)
            .put(JSONObject().put("body", "zamansız"))
            .put(JSONObject().put("replacedAt", 1))

        assertEquals(revisions, TextRevisionJson.decode(array.toString()))
        assertEquals(emptyList<TextRevision>(), TextRevisionJson.decode("[]"))
    }

    @Test
    fun shoppingItemRoundTripsAndInvalidTextDecodesToNull() {
        val item = ShoppingItem(BigDecimal("1.5"), "kg", "Manav")

        assertEquals(item, ShoppingItemJson.decode(ShoppingItemJson.encode(item).toString()))
        assertNull(ShoppingItemJson.decode("bozuk"))
    }

    @Test
    fun sharedListAccessKeepsOnlyUuids() {
        val id = "123e4567-e89b-12d3-a456-426614174000"

        assertEquals(setOf(id), SharedListAccessJson.decode(JSONArray(listOf(id, "x", id))))
        assertEquals(emptySet<String>(), SharedListAccessJson.decode(null))
    }
}
