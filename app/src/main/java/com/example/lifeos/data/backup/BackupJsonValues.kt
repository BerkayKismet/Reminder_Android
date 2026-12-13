package com.example.lifeos.data.backup

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

internal fun JSONObject.optLocalDate(key: String): LocalDate? {
    if (isNull(key)) return null
    val raw = optString(key).trim()
    if (raw.isEmpty()) return null
    return runCatching { LocalDate.parse(raw) }.getOrNull()
}

internal fun JSONObject.optIntOrNull(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    return optInt(key)
}

internal fun <T> Iterable<T>.toBackupJsonArray(encode: (T) -> JSONObject): JSONArray =
    JSONArray().apply {
        forEach { put(encode(it)) }
    }
