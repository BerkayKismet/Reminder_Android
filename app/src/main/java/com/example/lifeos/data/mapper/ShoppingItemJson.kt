package com.example.lifeos.data.mapper

import android.util.JsonReader
import android.util.JsonToken
import com.example.lifeos.domain.model.ShoppingItem
import org.json.JSONObject

internal object ShoppingItemJson {
    fun encode(item: ShoppingItem): JSONObject = JSONObject()
        .put("amount", item.amount.toPlainString())
        .put("unit", item.unit)
        .put("aisle", item.aisle)

    fun decode(json: JSONObject): ShoppingItem? = ShoppingItem.parse(
        json.optString("amount"), json.optString("unit"), json.optString("aisle"),
    )

    fun decode(json: String): ShoppingItem? = runCatching { decode(JSONObject(json)) }.getOrNull()

    fun read(reader: JsonReader): ShoppingItem = with(reader) {
        val fields = mutableMapOf<String, String>()
        beginObject()
        while (hasNext()) {
            val key = nextName()
            require(key in setOf("amount", "unit", "aisle") && key !in fields)
            require(peek() == JsonToken.STRING)
            fields[key] = nextString()
        }
        endObject()
        require(fields.size == 3)
        checkNotNull(ShoppingItem.parse(fields.getValue("amount"), fields.getValue("unit"), fields.getValue("aisle")))
    }
}
