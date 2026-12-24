package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.AssetMaintenance
import com.example.lifeos.domain.model.MaintenanceRecord
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

internal object AssetMaintenanceJson {
    fun encode(ledger: AssetMaintenance): JSONObject? {
        if (ledger == AssetMaintenance()) return null
        val records = JSONArray()
        ledger.records.forEach { record ->
            records.put(
                JSONObject()
                    .put("id", record.id)
                    .put("date", record.date.toString())
                    .put("work", record.work)
                    .put("km", record.km)
                    .put("costMinor", record.costMinor)
                    .put("currencyCode", record.currencyCode)
                    .put("serviceNote", record.serviceNote),
            )
        }
        return JSONObject()
            .put("records", records)
            .put("baseDate", ledger.baseDate?.toString())
            .put("dueKm", ledger.dueKm)
            .put("everyKm", ledger.everyKm)
            .put("odometerKm", ledger.odometerKm)
            .put("openedCycle", ledger.openedCycle)
    }

    fun decode(obj: JSONObject?): AssetMaintenance {
        if (obj == null) return AssetMaintenance()
        val array = obj.optJSONArray("records") ?: JSONArray()
        val records = (0 until array.length()).mapNotNull { index ->
            val entry = array.optJSONObject(index) ?: return@mapNotNull null
            val id = entry.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val date = entry.date("date") ?: return@mapNotNull null
            MaintenanceRecord(
                id = id,
                date = date,
                work = entry.optString("work"),
                km = entry.count("km"),
                costMinor = if (entry.isNull("costMinor")) {
                    null
                } else {
                    entry.optLong("costMinor", -1L).takeIf { it >= 0L }
                },
                currencyCode = entry.optString("currencyCode").ifBlank { "TRY" },
                serviceNote = entry.optString("serviceNote"),
            )
        }.distinctBy(MaintenanceRecord::id)
        return AssetMaintenance(
            records = records,
            baseDate = obj.date("baseDate"),
            dueKm = obj.count("dueKm"),
            everyKm = obj.count("everyKm")?.takeIf { it > 0 },
            odometerKm = obj.count("odometerKm"),
            openedCycle = (obj.opt("openedCycle") as? String)?.takeIf { it.isNotBlank() },
        )
    }

    private fun JSONObject.date(key: String): LocalDate? =
        runCatching { LocalDate.parse(optString(key)) }.getOrNull()

    private fun JSONObject.count(key: String): Int? =
        if (isNull(key)) null else optInt(key, -1).takeIf { it >= 0 }
}
