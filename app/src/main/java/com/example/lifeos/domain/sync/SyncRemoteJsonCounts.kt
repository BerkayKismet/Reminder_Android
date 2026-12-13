package com.example.lifeos.domain.sync

/**
 * Sync önizlemesi için uzak JSON dizi uzunlukları.
 * Android [org.json.JSONObject] kullanmaz; JVM unit testlerinde de çalışır.
 */
object SyncRemoteJsonCounts {
    fun arrayLength(plainJson: String, key: String): Int {
        val marker = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\\[")
            .find(plainJson)
            ?: return 0
        var index = marker.range.last + 1
        var depth = 1
        var inString = false
        var escaped = false
        var items = 0
        var expectingValue = true

        while ((index < plainJson.length) && (depth > 0)) {
            val char = plainJson[index]
            when {
                escaped -> escaped = false
                inString && (char == '\\') -> escaped = true
                char == '"' -> inString = !inString
                inString -> Unit
                (char == '[') || (char == '{') -> {
                    if ((depth == 1) && expectingValue) {
                        items++
                        expectingValue = false
                    }
                    depth++
                }
                (char == ']') || (char == '}') -> depth--
                (depth == 1) && (char == ',') -> expectingValue = true
                (depth == 1) && expectingValue && !char.isWhitespace() -> {
                    items++
                    expectingValue = false
                }
            }
            index++
        }
        return items
    }
}
