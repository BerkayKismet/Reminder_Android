package com.example.lifeos.data.backup

import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.model.FamilyCalendarResponse
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject

internal object FamilyCalendarJson {
    const val MAX_BYTES = 64 * 1024
    private const val FORMAT = "lifeos-family-calendar"

    fun encode(response: FamilyCalendarResponse): JSONObject = JSONObject()
        .put("format", FORMAT)
        .put("version", 1)
        .put("sharingId", response.sharingId)
        .put("date", response.day.date.toString())
        .put("zone", response.day.zone.id)
        .put("member", response.member)
        .put("updatedAt", response.updatedAt.toEpochMilli())
        .put("busy", JSONArray(response.busy.map { JSONArray(listOf(it.start, it.end)) }))

    fun decode(json: JSONObject): FamilyCalendarResponse {
        require(json.getString("format") == FORMAT && json.getInt("version") == 1)
        val busy = json.getJSONArray("busy")
        require(busy.length() <= 1440)
        return FamilyCalendarResponse(
            sharingId = json.getString("sharingId"),
            day = FamilyCalendarDay(LocalDate.parse(json.getString("date")), ZoneId.of(json.getString("zone"))),
            member = json.getString("member"),
            updatedAt = Instant.ofEpochMilli(json.getLong("updatedAt")),
            busy = List(busy.length()) { index ->
                val range = busy.getJSONArray(index)
                require(range.length() == 2)
                BusyMinutes(range.getInt(0), range.getInt(1))
            },
        )
    }
}
