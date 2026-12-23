package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.RecordText
import com.example.lifeos.domain.model.TextRevision
import org.json.JSONArray
import org.json.JSONObject

internal object TextRevisionJson {
    fun encode(revisions: List<TextRevision>): JSONArray = JSONArray().apply {
        revisions.forEach { revision ->
            put(
                JSONObject()
                    .put("body", revision.text.body)
                    .put("title", revision.text.title)
                    .put("replacedAt", revision.replacedAt),
            )
        }
    }

    fun decode(value: String): List<TextRevision> =
        if (value == "[]") emptyList() else decode(JSONArray(value))

    fun decode(array: JSONArray?): List<TextRevision> = buildList {
        if (array == null) return@buildList
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val body = item.opt("body") as? String ?: continue
            val replacedAt = item.optLong("replacedAt", -1)
            if (replacedAt < 0) continue
            add(TextRevision(RecordText(body, item.opt("title") as? String), replacedAt))
        }
    }
}
