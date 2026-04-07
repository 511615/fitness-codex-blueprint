package com.example.workoutapp.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogBrowsePositionBarTest {
    @Test
    fun `returns null when there are no content items`() {
        assertNull(calculateCatalogBrowsePosition(totalCount = 0, firstVisibleItemIndex = 0))
    }

    @Test
    fun `uses first visible content item for top of list`() {
        val position = requireNotNull(calculateCatalogBrowsePosition(totalCount = 246, firstVisibleItemIndex = 0))

        assertEquals(1, position.currentIndex)
        assertEquals(246, position.totalCount)
        assertEquals(0f, position.progressFraction, 0.0001f)
    }

    @Test
    fun `accounts for header items before content`() {
        val position =
            requireNotNull(
                calculateCatalogBrowsePosition(
                    totalCount = 100,
                    firstVisibleItemIndex = 5,
                    contentStartIndex = 3,
                ),
            )

        assertEquals(3, position.currentIndex)
        assertEquals(100, position.totalCount)
        assertEquals(2f / 99f, position.progressFraction, 0.0001f)
    }

    @Test
    fun `clamps to end of content list`() {
        val position =
            requireNotNull(
                calculateCatalogBrowsePosition(
                    totalCount = 12,
                    firstVisibleItemIndex = 99,
                    contentStartIndex = 2,
                ),
            )

        assertEquals(12, position.currentIndex)
        assertEquals(1f, position.progressFraction, 0.0001f)
    }
}
