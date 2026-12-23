package com.example.lifeos.data.backup

import com.example.lifeos.data.local.entity.NoteLinkEntity
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.data.mapper.toEntity
import org.json.JSONArray
import org.json.JSONObject

internal object BackupNoteLinkJson {
    fun encode(links: List<NoteLinkEntity>): JSONArray = JSONArray().apply {
        links.forEach { link ->
            put(JSONObject()
                .put("noteId", link.noteId)
                .put("kind", link.kind)
                .put("targetId", link.targetId)
                .put("subtaskId", link.subtaskId))
        }
    }

    fun decode(array: JSONArray?): List<NoteLinkEntity> = buildList {
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val noteId = row.optLong("noteId")
            val targetId = row.optLong("targetId")
            val kind = NoteLinkKind.entries.find { it.name == row.optString("kind") } ?: continue
            val subtaskId = row.optString("subtaskId", "")
            if (noteId <= 0 || targetId <= 0) continue
            if (noteId == targetId && kind in setOf(NoteLinkKind.NOTE, NoteLinkKind.TASK)) continue
            if (subtaskId.isNotEmpty() && kind != NoteLinkKind.TASK) continue
            add(NoteLink.between(noteId, kind, targetId).copy(subtaskId = subtaskId).toEntity())
        }
    }.distinct()
}
