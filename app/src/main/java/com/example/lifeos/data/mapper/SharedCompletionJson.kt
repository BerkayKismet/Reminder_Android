package com.example.lifeos.data.mapper

import android.util.JsonReader
import android.util.JsonToken
import com.example.lifeos.domain.model.SharedCompletion
import org.json.JSONObject

internal object SharedCompletionJson {
    fun encode(completion: SharedCompletion): JSONObject = JSONObject()
        .put("at", completion.at)
        .put("by", completion.by)

    fun decode(json: String): SharedCompletion = JsonReader(json.reader()).use(::read)

    fun read(reader: JsonReader): SharedCompletion = with(reader) {
        var at: Long? = null
        var by: String? = null
        beginObject()
        while (hasNext()) {
            when (nextName()) {
                "at" -> {
                    require(peek() == JsonToken.NUMBER)
                    at = nextLong()
                }
                "by" -> {
                    require(peek() == JsonToken.STRING)
                    by = nextString()
                }
                else -> error("Unknown shared completion field")
            }
        }
        endObject()
        SharedCompletion(checkNotNull(at), by)
    }
}
