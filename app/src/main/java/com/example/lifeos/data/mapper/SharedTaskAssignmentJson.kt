package com.example.lifeos.data.mapper

import android.util.JsonReader
import android.util.JsonToken
import com.example.lifeos.domain.model.SharedTaskAssignment
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

internal object SharedTaskAssignmentJson {
    fun encode(assignment: SharedTaskAssignment): JSONObject = JSONObject()
        .put("members", JSONArray(assignment.members))
        .put("startWeek", assignment.startWeek?.toString())
        .put("handoffWeek", assignment.handoff?.week?.toString())
        .put("handoffMember", assignment.handoff?.member)

    fun decode(json: String): SharedTaskAssignment = JsonReader(json.reader()).use { reader ->
        read(reader).also { require(reader.peek() == JsonToken.END_DOCUMENT) }
    }

    fun read(reader: JsonReader): SharedTaskAssignment = with(reader) {
        val keys = mutableSetOf<String>()
        var members: List<String>? = null
        var start: LocalDate? = null
        var handoffWeek: LocalDate? = null
        var handoffMember: String? = null
        beginObject()
        while (hasNext()) {
            val key = nextName()
            require(keys.add(key))
            when (key) {
                "members" -> members = buildList {
                    beginArray()
                    while (hasNext()) {
                        require(size < SharedTaskAssignment.MAX_MEMBERS)
                        add(readString())
                    }
                    endArray()
                }
                "startWeek" -> start = LocalDate.parse(readString())
                "handoffWeek" -> handoffWeek = LocalDate.parse(readString())
                "handoffMember" -> handoffMember = readString()
                else -> error("Unknown shared task assignment field")
            }
        }
        endObject()
        require((handoffWeek == null) == (handoffMember == null))
        SharedTaskAssignment(
            checkNotNull(members), start,
            handoffWeek?.let { SharedTaskAssignment.WeeklyHandoff(it, checkNotNull(handoffMember)) },
        )
    }

    private fun JsonReader.readString(): String {
        require(peek() == JsonToken.STRING)
        return nextString()
    }
}
