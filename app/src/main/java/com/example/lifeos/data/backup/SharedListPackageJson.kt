package com.example.lifeos.data.backup

import android.util.JsonReader
import android.util.JsonToken
import com.example.lifeos.data.mapper.SharedListRevisionJson
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.SharedListRevision
import org.json.JSONArray
import org.json.JSONObject

internal object SharedListPackageJson {
    const val MAX_BYTES = 2 * 1024 * 1024
    private const val FORMAT = "lifeos-shared-list"
    private const val LEGACY_VERSION = 1
    private const val REVISION_VERSION = 2
    private const val ASSIGNMENT_VERSION = 3
    private const val SHOPPING_VERSION = 4
    private const val COMPLETION_VERSION = 5

    fun encode(snapshot: SharedListPackage): ByteArray {
        val versions = snapshot.revisions
        val rows = JSONArray()
        if (versions == null) {
            snapshot.rows.forEach { row ->
                rows.put(JSONObject().put("title", row.title).put("isCompleted", row.isCompleted))
            }
        } else {
            versions.forEach { rows.put(SharedListRevisionJson.encode(it)) }
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", when {
                versions == null -> LEGACY_VERSION
                snapshot.rows.any { it.completion != null } -> COMPLETION_VERSION
                snapshot.rows.any { it.shoppingItem != null } -> SHOPPING_VERSION
                snapshot.rows.any { it.assignment != null } -> ASSIGNMENT_VERSION
                else -> REVISION_VERSION
            })
            .put("packageId", snapshot.packageId)
            .put("displayName", snapshot.displayName)
            .put(if (versions == null) "rows" else "revisions", rows)
            .toString().toByteArray(Charsets.UTF_8)
            .also { require(it.size <= MAX_BYTES) }
    }

    fun decode(bytes: ByteArray): SharedListPackage {
        require(bytes.size <= MAX_BYTES)
        val json = bytes.decodeToString(throwOnInvalidSequence = true)
        return JsonReader(json.reader()).use { reader ->
            var packageId: String? = null
            var displayName: String? = null
            var rows: List<SharedListPackage.Row>? = null
            var revisions: List<SharedListRevision>? = null
            var version: Int? = null
            val keys = reader.readFields { key ->
                when (key) {
                    "format" -> require(reader.readString() == FORMAT)
                    "version" -> {
                        require(reader.peek() == JsonToken.NUMBER)
                        version = reader.nextString().toInt()
                    }
                    "packageId" -> packageId = reader.readString()
                    "displayName" -> displayName = reader.readString()
                    "rows" -> rows = reader.readRows()
                    "revisions" -> revisions = reader.readRevisions()
                    else -> error("Unknown list package field")
                }
            }
            require(keys.size == 5 && reader.peek() == JsonToken.END_DOCUMENT)
            val values = when (version) {
                LEGACY_VERSION -> checkNotNull(rows)
                REVISION_VERSION, ASSIGNMENT_VERSION, SHOPPING_VERSION, COMPLETION_VERSION -> checkNotNull(revisions).mapNotNull { it.row }
                else -> error("Unsupported shared list version")
            }
            require(version in setOf(ASSIGNMENT_VERSION, SHOPPING_VERSION, COMPLETION_VERSION) || values.none { it.assignment != null })
            require(version in setOf(SHOPPING_VERSION, COMPLETION_VERSION) || values.none { it.shoppingItem != null })
            require(version == COMPLETION_VERSION || values.none { it.completion != null })
            SharedListPackage(checkNotNull(packageId), checkNotNull(displayName), values, revisions)
        }
    }

    private fun JsonReader.readRevisions(): List<SharedListRevision> = buildList {
        beginArray()
        while (hasNext()) {
            require(size < SharedListPackage.MAX_REVISIONS)
            add(SharedListRevisionJson.read(this@readRevisions))
        }
        endArray()
    }

    private fun JsonReader.readRows(): List<SharedListPackage.Row> = buildList {
        beginArray()
        while (hasNext()) {
            require(size < SharedListPackage.MAX_ROWS)
            var title: String? = null
            var completed: Boolean? = null
            readFields { key ->
                when (key) {
                    "title" -> title = readString()
                    "isCompleted" -> completed = nextBoolean()
                    else -> error("Unknown list row field")
                }
            }
            add(SharedListPackage.Row(checkNotNull(title), checkNotNull(completed)))
        }
        endArray()
    }

    private fun JsonReader.readFields(read: (String) -> Unit): Set<String> {
        val keys = mutableSetOf<String>()
        beginObject()
        while (hasNext()) {
            val key = nextName()
            require(keys.add(key))
            read(key)
        }
        endObject()
        return keys
    }

    private fun JsonReader.readString(): String {
        require(peek() == JsonToken.STRING)
        return nextString()
    }
}
