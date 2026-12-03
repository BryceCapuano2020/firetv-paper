package dev.paper.home.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollWindowTest {

    private val firstSixRows = ScrollWindow(firstVisible = 0, capacity = 6)

    @Test
    fun `focus inside the window keeps it still`() {
        assertEquals(firstSixRows, firstSixRows.following(5))
    }

    @Test
    fun `focus below the window moves it down just enough`() {
        assertEquals(1, firstSixRows.following(6).firstVisible)
        assertEquals(9, firstSixRows.following(14).firstVisible)
    }

    @Test
    fun `focus above the window brings that row to the top`() {
        assertEquals(3, ScrollWindow(firstVisible = 8, capacity = 6).following(3).firstVisible)
    }

    @Test
    fun `capacity never drops below one row`() {
        assertEquals(1, firstSixRows.withCapacity(0).capacity)
    }
}
