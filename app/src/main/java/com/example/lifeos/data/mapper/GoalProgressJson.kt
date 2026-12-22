package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.GoalProgressEntry
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

internal object GoalProgressJson {
    fun encode(entries: List<GoalProgressEntry>): JSONArray = JSONArray().apply {
        entries.forEach { entry ->
            put(JSONObject().put("date", entry.date.toString()).put("amount", entry.amount))
        }
    }

    fun decode(array: JSONArray?): List<GoalProgressEntry> {
        if (array == null) return emptyList()
        val entries = List(array.length()) { index ->
            val value = array.getJSONObject(index)
            GoalProgressEntry(LocalDate.parse(value.getString("date")), value.getInt("amount"))
        }
        require(entries.distinctBy { it.date }.size == entries.size)
        return entries.sortedBy { it.date }
    }
}
