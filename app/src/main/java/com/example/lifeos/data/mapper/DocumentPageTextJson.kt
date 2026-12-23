package com.example.lifeos.data.mapper

import org.json.JSONObject

internal object DocumentPageTextJson {
    fun decodeStored(json: String?): Map<Int, String> = decode(json?.let { JSONObject(it) })

    fun encodeStored(pages: Map<Int, String>): String? =
        pages.takeIf { it.isNotEmpty() }?.let { encode(it).toString() }

    fun decode(json: JSONObject?): Map<Int, String> = buildMap {
        if (json == null) return@buildMap
        for (key in json.keys()) {
            val page = key.toIntOrNull()?.takeIf { it in 0 until Int.MAX_VALUE } ?: continue
            val text = json.opt(key) as? String ?: continue
            if (text.isNotBlank()) put(page, text)
        }
    }

    fun encode(pages: Map<Int, String>): JSONObject = JSONObject().apply {
        pages.forEach { (page, text) -> put(page.toString(), text) }
    }
}
