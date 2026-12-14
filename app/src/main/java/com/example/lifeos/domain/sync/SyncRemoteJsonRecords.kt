package com.example.lifeos.domain.sync

/**
 * Sync farkı için uzak JSON’dan kimlik + başlık çıkarır.
 * Android [org.json.JSONObject] kullanmaz; JVM unit testlerinde de çalışır.
 */
object SyncRemoteJsonRecords {
    fun records(
        plainJson: String,
        arrayKey: String,
        titleKeys: List<String>,
    ): List<SyncRecordRef> {
        require(titleKeys.isNotEmpty())
        val arrayBody = arrayBody(plainJson, arrayKey) ?: return emptyList()
        return topLevelObjects(arrayBody).mapNotNull { obj ->
            val id = longField(obj, "id") ?: return@mapNotNull null
            val title = titleKeys
                .asSequence()
                .mapNotNull { stringField(obj, it) }
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() }
                ?: return@mapNotNull null
            SyncRecordRef(id = id, title = title)
        }
    }

    private fun arrayBody(plainJson: String, key: String): String? {
        val marker = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\\[")
            .find(plainJson)
            ?: return null
        var index = marker.range.last + 1
        var depth = 1
        var inString = false
        var escaped = false
        val start = index
        while ((index < plainJson.length) && (depth > 0)) {
            val char = plainJson[index]
            when {
                escaped -> escaped = false
                inString && (char == '\\') -> escaped = true
                char == '"' -> inString = !inString
                inString -> Unit
                (char == '[') || (char == '{') -> depth++
                char == ']' -> {
                    depth--
                    if (depth == 0) {
                        return plainJson.substring(start, index)
                    }
                }
                char == '}' -> depth--
            }
            index++
        }
        return null
    }

    private fun topLevelObjects(arrayBody: String): List<String> {
        val objects = mutableListOf<String>()
        var index = 0
        var inString = false
        var escaped = false
        while (index < arrayBody.length) {
            val char = arrayBody[index]
            when {
                escaped -> escaped = false
                inString && (char == '\\') -> escaped = true
                char == '"' -> inString = !inString
                inString -> Unit
                char == '{' -> {
                    val end = matchingBrace(arrayBody, index) ?: return objects
                    objects += arrayBody.substring(index, end + 1)
                    index = end
                }
            }
            index++
        }
        return objects
    }

    private fun matchingBrace(source: String, openIndex: Int): Int? {
        var depth = 0
        var inString = false
        var escaped = false
        for (index in openIndex until source.length) {
            val char = source[index]
            when {
                escaped -> escaped = false
                inString && (char == '\\') -> escaped = true
                char == '"' -> inString = !inString
                inString -> Unit
                char == '{' -> depth++
                char == '}' -> {
                    depth--
                    if (depth == 0) return index
                }
            }
        }
        return null
    }

    private fun longField(objectJson: String, key: String): Long? {
        val match = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+)")
            .find(objectJson)
            ?: return null
        return match.groupValues[1].toLongOrNull()
    }

    private fun stringField(objectJson: String, key: String): String? {
        // Kotlin "\\\\." → pattern \\. → engine: escaped char; "[^\\\\\"]" → [^\\\"].
        val match = Regex(
            "\"" + Regex.escape(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\\\\\"])*)\"",
        ).find(objectJson) ?: return null
        return unescapeJsonString(match.groupValues[1])
    }

    private fun unescapeJsonString(raw: String): String {
        val out = StringBuilder(raw.length)
        var index = 0
        while (index < raw.length) {
            val char = raw[index]
            if ((char != '\\') || (index + 1 >= raw.length)) {
                out.append(char)
                index++
                continue
            }
            when (val next = raw[index + 1]) {
                '"', '\\', '/' -> {
                    out.append(next)
                    index += 2
                }
                'b' -> {
                    out.append('\b')
                    index += 2
                }
                'f' -> {
                    out.append('\u000c')
                    index += 2
                }
                'n' -> {
                    out.append('\n')
                    index += 2
                }
                'r' -> {
                    out.append('\r')
                    index += 2
                }
                't' -> {
                    out.append('\t')
                    index += 2
                }
                'u' -> {
                    if (index + 5 >= raw.length) {
                        out.append(char)
                        index++
                    } else {
                        val hex = raw.substring(index + 2, index + 6)
                        val code = hex.toIntOrNull(16)
                        if (code == null) {
                            out.append(char)
                            index++
                        } else {
                            out.append(code.toChar())
                            index += 6
                        }
                    }
                }
                else -> {
                    out.append(char)
                    index++
                }
            }
        }
        return out.toString()
    }
}
