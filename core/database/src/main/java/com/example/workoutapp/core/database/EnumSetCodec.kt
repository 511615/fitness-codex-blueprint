package com.example.workoutapp.core.database

internal fun <T : Enum<T>> Set<T>.encodeEnumSet(): String = joinToString(separator = ",") { it.name }

internal fun <T : Enum<T>> String.decodeEnumSet(constructor: (String) -> T): Set<T> {
    if (isBlank()) return emptySet()
    return split(",")
        .filter { it.isNotBlank() }
        .map(constructor)
        .toSet()
}
