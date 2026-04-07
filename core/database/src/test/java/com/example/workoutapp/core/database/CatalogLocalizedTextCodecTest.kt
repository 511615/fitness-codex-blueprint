package com.example.workoutapp.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogLocalizedTextCodecTest {
    @Test
    fun `encodes localized payloads for search and decode`() {
        val encoded =
            CatalogLocalizedTextCodec.encode(
                CatalogLocalizedText(
                    en = "Band Face Pull",
                    zh = "Band Face Pull ZH",
                ),
            )

        val decoded = CatalogLocalizedTextCodec.decode(encoded)

        assertEquals("Band Face Pull", decoded.en)
        assertEquals("Band Face Pull ZH", decoded.zh)
        assertEquals(listOf("Band Face Pull", "Band Face Pull ZH"), CatalogLocalizedTextCodec.searchTerms(encoded))
    }

    @Test
    fun `falls back to mirrored text for legacy string values`() {
        val encoded = CatalogLocalizedTextCodec.encodeFromJsonValue("Chicken Breast")
        val decoded = CatalogLocalizedTextCodec.decode(encoded)

        assertEquals("Chicken Breast", decoded.en)
        assertEquals("Chicken Breast", decoded.zh)
        assertTrue(CatalogLocalizedTextCodec.searchTerms(encoded).contains("Chicken Breast"))
    }
}
