package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.PersonContact
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

internal object PersonContactJson {
    fun encode(history: List<PersonContact>): JSONArray = JSONArray().apply {
        history.forEach { contact ->
            put(JSONObject().put("id", contact.id).put("date", contact.date.toString()).put("note", contact.note))
        }
    }

    fun decode(array: JSONArray?): List<PersonContact> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val entry = array.optJSONObject(index) ?: return@mapNotNull null
            val id = entry.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val date = runCatching { LocalDate.parse(entry.optString("date")) }.getOrNull()
                ?: return@mapNotNull null
            PersonContact(id, date, entry.optString("note"))
        }.distinctBy(PersonContact::id)
    }
}
