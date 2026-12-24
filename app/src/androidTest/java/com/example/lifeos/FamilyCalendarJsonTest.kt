package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.FamilyCalendarJson
import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.model.FamilyCalendarResponse
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FamilyCalendarJsonTest {
    @Test
    fun responseRoundTripsWithOnlyCalendarSharingFields() {
        val reply = FamilyCalendarResponse(
            "be58f124-45eb-47c5-8aa2-0251321c04ae",
            FamilyCalendarDay(LocalDate.of(2026, 12, 24), ZoneId.of("Europe/Istanbul")),
            "Ada",
            Instant.parse("2026-12-23T12:00:00Z"),
            listOf(BusyMinutes(540, 600)),
        )
        val json = JSONObject(FamilyCalendarJson.encode(reply).toString())
        assertEquals(
            setOf("format", "version", "sharingId", "date", "zone", "member", "updatedAt", "busy"),
            json.keys().asSequence().toSet(),
        )
        assertEquals("[[540,600]]", json.getJSONArray("busy").toString())
        assertEquals(reply, FamilyCalendarJson.decode(json))
        json.put("busy", org.json.JSONArray("[[600,540]]"))
        assertThrows(IllegalArgumentException::class.java) { FamilyCalendarJson.decode(json) }
    }
}
