package com.example.lifeos.data.backup

import com.example.lifeos.domain.model.Notebook
import org.json.JSONArray
import org.json.JSONObject

internal object BackupNotebookJson {
    fun encode(notebooks: List<Notebook>): JSONArray = notebooks.toBackupJsonArray { notebook ->
        JSONObject().put("id", notebook.id).put("title", notebook.title)
    }

    fun decode(array: JSONArray?): List<Notebook> {
        if (array == null) return emptyList()
        val notebooks = (0 until array.length()).map { index ->
            val record = array.getJSONObject(index)
            val id = record.getLong("id")
            val title = record.getString("title").trim()
            require(id > 0 && title.isNotEmpty())
            Notebook(id, title)
        }
        require(notebooks.distinctBy { it.id }.size == notebooks.size)
        return notebooks
    }
}
