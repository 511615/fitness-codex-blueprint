package com.example.workoutapp.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TopLevelDestinationsTest {
    @Test
    fun `top level destinations remain unique and complete`() {
        val routes = TopLevelDestinations.all.map { it.route.route }

        assertEquals(5, routes.size)
        assertEquals(routes.distinct().size, routes.size)
        assertTrue(routes.containsAll(listOf("home", "planner", "workout", "report", "profile")))
    }
}
