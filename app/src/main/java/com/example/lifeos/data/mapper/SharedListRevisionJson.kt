package com.example.lifeos.data.mapper

import android.util.JsonReader
import android.util.JsonToken
import com.example.lifeos.domain.model.SharedCompletion
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.SharedListRevision
import com.example.lifeos.domain.model.SharedListTrackedRow
import com.example.lifeos.domain.model.SharedTaskAssignment
import com.example.lifeos.domain.model.ShoppingItem
import org.json.JSONArray
import org.json.JSONObject

internal object SharedListRevisionJson {
    fun encode(revision: SharedListRevision): JSONObject = JSONObject()
        .put("rowId", revision.rowId)
        .put("revisionId", revision.revisionId)
        .put("ancestors", JSONArray(revision.ancestors.sorted()))
        .put("title", revision.row?.title ?: JSONObject.NULL)
        .put("isCompleted", revision.row?.isCompleted ?: JSONObject.NULL)
        .put("assignment", revision.row?.assignment?.let(SharedTaskAssignmentJson::encode))
        .put("shoppingItem", revision.row?.shoppingItem?.let(ShoppingItemJson::encode))
        .put("completion", revision.row?.completion?.let(SharedCompletionJson::encode))

    fun read(reader: JsonReader): SharedListRevision = with(reader) {
        val keys = mutableSetOf<String>()
        var rowId: String? = null
        var revisionId: String? = null
        var ancestors: Set<String>? = null
        var title: String? = null
        var completed: Boolean? = null
        var assignment: SharedTaskAssignment? = null
        var shoppingItem: ShoppingItem? = null
        var completion: SharedCompletion? = null
        beginObject()
        while (hasNext()) {
            val field = nextName()
            require(keys.add(field))
            when (field) {
                "rowId" -> rowId = readString()
                "revisionId" -> revisionId = readString()
                "ancestors" -> ancestors = buildSet {
                    beginArray()
                    while (hasNext()) require(add(readString()))
                    endArray()
                }
                "title" -> if (peek() == JsonToken.NULL) nextNull() else title = readString()
                "isCompleted" -> if (peek() == JsonToken.NULL) nextNull() else completed = nextBoolean()
                "assignment" -> assignment = SharedTaskAssignmentJson.read(this)
                "shoppingItem" -> shoppingItem = ShoppingItemJson.read(this)
                "completion" -> completion = SharedCompletionJson.read(this)
                else -> error("Unknown shared list revision field")
            }
        }
        endObject()
        require((keys - setOf("assignment", "shoppingItem", "completion")).size == 5 && ((title == null) == (completed == null)))
        require(title != null || (assignment == null && shoppingItem == null && completion == null))
        SharedListRevision(
            checkNotNull(rowId), checkNotNull(revisionId), checkNotNull(ancestors),
            title?.let { SharedListPackage.Row(it, checkNotNull(completed), assignment, shoppingItem, completion) },
        )
    }

    fun encodeTracked(rows: List<SharedListTrackedRow>): JSONArray = JSONArray().apply {
        rows.forEach { row ->
            put(JSONObject().put("taskId", row.taskId).put("revision", encode(row.revision)))
        }
    }

    fun decodeTracked(array: JSONArray?): List<SharedListTrackedRow> = buildList {
        for (index in 0 until (array?.length() ?: 0)) {
            val entry = checkNotNull(array).getJSONObject(index)
            val revision = JsonReader(entry.getJSONObject("revision").toString().reader()).use(::read)
            add(SharedListTrackedRow(entry.optLong("taskId").takeIf { it > 0 }, revision))
        }
        require(map { it.revision.rowId }.toSet().size == size)
        val taskIds = mapNotNull { it.taskId }
        require(taskIds.toSet().size == taskIds.size)
    }

    private fun JsonReader.readString(): String {
        require(peek() == JsonToken.STRING)
        return nextString()
    }
}
