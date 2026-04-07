package com.example.workoutapp.core.database

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class CatalogLocalizedText(
    val en: String,
    val zh: String,
)

internal object CatalogLocalizedTextCodec {
    private const val PAYLOAD_PREFIX: String = "\u001D"
    private const val PAYLOAD_SEPARATOR: String = "\u001E"

    fun encode(text: CatalogLocalizedText): String = "$PAYLOAD_PREFIX${text.en}$PAYLOAD_SEPARATOR${text.zh}"

    fun decode(
        raw: String,
        fallback: ((String) -> CatalogLocalizedText)? = null,
    ): CatalogLocalizedText {
        if (raw.startsWith(PAYLOAD_PREFIX)) {
            val body = raw.removePrefix(PAYLOAD_PREFIX)
            val separatorIndex = body.indexOf(PAYLOAD_SEPARATOR)
            if (separatorIndex >= 0) {
                return CatalogLocalizedText(
                    en = body.substring(0, separatorIndex),
                    zh = body.substring(separatorIndex + PAYLOAD_SEPARATOR.length),
                )
            }
        }
        return fallback?.invoke(raw) ?: CatalogLocalizedText(en = raw, zh = raw)
    }

    fun resolve(
        context: Context,
        raw: String,
        fallback: ((String) -> CatalogLocalizedText)? = null,
    ): String {
        val localized = decode(raw, fallback)
        return if (context.isChineseLocale()) {
            localized.zh.ifBlank { localized.en }
        } else {
            localized.en.ifBlank { localized.zh }
        }
    }

    fun searchTerms(
        raw: String,
        fallback: ((String) -> CatalogLocalizedText)? = null,
    ): List<String> {
        val localized = decode(raw, fallback)
        return listOf(localized.en, localized.zh)
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinct()
    }

    fun encodeFromJsonValue(
        value: Any?,
        fallback: ((String) -> CatalogLocalizedText)? = null,
    ): String =
        when (value) {
            is JSONObject -> {
                val en = value.optString("en").trim()
                val zh = value.optString("zh").trim()
                require(en.isNotBlank()) { "Missing localized text field 'en'" }
                require(zh.isNotBlank()) { "Missing localized text field 'zh'" }
                encode(CatalogLocalizedText(en = en, zh = zh))
            }
            is String -> encode(fallback?.invoke(value) ?: CatalogLocalizedText(en = value, zh = value))
            else -> error("Unsupported localized text value: $value")
        }

    fun encodeListFromJsonArray(
        array: JSONArray?,
        fallback: ((String) -> CatalogLocalizedText)? = null,
    ): List<String> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (index in 0 until array.length()) {
                add(encodeFromJsonValue(array.get(index), fallback))
            }
        }
    }
}

internal fun Context.isChineseLocale(): Boolean = resources.configuration.locales[0]?.language?.startsWith("zh") == true
