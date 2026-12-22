package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.DecisionEntry
import com.example.lifeos.domain.model.DecisionNote
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

internal object DecisionNoteJson {
    fun encode(note: DecisionNote?): String? = note?.let(::toJson)?.toString()

    fun decode(value: String?): DecisionNote? = value?.let { fromJson(JSONObject(it)) }

    fun toJson(note: DecisionNote): JSONObject = JSONObject()
        .put("agenda", note.agenda)
        .put("options", note.options)
        .put("rationale", note.rationale)
        .put("reviewDate", note.reviewDate?.toString())
        .put("reviewTaskId", note.reviewTaskId)
        .put("creationId", note.creationId)
        .put("decisions", JSONArray().apply {
            note.decisions.forEach { entry ->
                put(
                    JSONObject()
                        .put("id", entry.id)
                        .put("text", entry.text)
                        .put("responsible", entry.responsible)
                        .put("taskId", entry.taskId),
                )
            }
        })

    fun fromJson(json: JSONObject): DecisionNote = DecisionNote(
        agenda = json.optString("agenda"),
        options = json.optString("options"),
        rationale = json.optString("rationale"),
        reviewDate = json.optString("reviewDate").takeIf(String::isNotBlank)?.let(LocalDate::parse),
        reviewTaskId = json.optLong("reviewTaskId").takeIf { it > 0 },
        creationId = json.optString("creationId").takeIf(String::isNotBlank),
        decisions = json.optJSONArray("decisions")?.let { entries ->
            List(entries.length()) { index ->
                val entry = entries.getJSONObject(index)
                DecisionEntry(
                    id = entry.getString("id"),
                    text = entry.getString("text"),
                    responsible = entry.optString("responsible"),
                    taskId = entry.optLong("taskId").takeIf { it > 0 },
                )
            }
        }.orEmpty(),
    )
}
