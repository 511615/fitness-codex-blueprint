package com.example.workoutapp.core.database

internal fun extractTopLevelObjects(
    source: String,
    arrayField: String,
): List<String> {
    val fieldIndex = source.indexOf("\"$arrayField\"")
    require(fieldIndex >= 0) { "Missing array field $arrayField" }
    val arrayStart = source.indexOf('[', fieldIndex)
    require(arrayStart >= 0) { "Missing opening bracket for $arrayField" }

    val objects = mutableListOf<String>()
    var arrayDepth = 1
    var objectDepth = 0
    var objectStart = -1
    var inString = false
    var escaped = false

    for (index in arrayStart + 1 until source.length) {
        val char = source[index]
        if (escaped) {
            escaped = false
            continue
        }
        if (char == '\\') {
            escaped = true
            continue
        }
        if (char == '"') {
            inString = !inString
            continue
        }
        if (inString) continue

        when (char) {
            '[' -> arrayDepth++
            ']' -> {
                arrayDepth--
                if (arrayDepth == 0) break
            }
            '{' -> {
                if (objectDepth == 0) objectStart = index
                objectDepth++
            }
            '}' -> {
                objectDepth--
                if (objectDepth == 0 && objectStart >= 0) {
                    objects += source.substring(objectStart, index + 1)
                    objectStart = -1
                }
            }
        }
    }
    return objects
}

internal fun String.stringField(name: String): String {
    val match = Regex("\"$name\"\\s*:\\s*\"([^\"]+)\"").find(this)
    return requireNotNull(match) { "Missing string field $name" }.groupValues[1]
}

internal fun String.stringArrayField(name: String): List<String> {
    val match = Regex("\"$name\"\\s*:\\s*\\[(.*?)]", setOf(RegexOption.DOT_MATCHES_ALL)).find(this)
    val body = requireNotNull(match) { "Missing array field $name" }.groupValues[1]
    return Regex("\"([^\"]+)\"").findAll(body).map { it.groupValues[1] }.toList()
}

internal fun String.numberField(name: String): Double {
    val match = Regex("\"$name\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").find(this)
    return requireNotNull(match) { "Missing number field $name" }.groupValues[1].toDouble()
}
