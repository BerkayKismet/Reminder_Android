package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.isSharedListUuid
import org.json.JSONArray

internal object SharedListAccessJson {
    fun decode(array: JSONArray?): Set<String> = buildSet {
        if (array == null) return@buildSet
        for (index in 0 until array.length()) {
            val id = array.optString(index)
            if (isSharedListUuid(id)) add(id)
        }
    }
}
