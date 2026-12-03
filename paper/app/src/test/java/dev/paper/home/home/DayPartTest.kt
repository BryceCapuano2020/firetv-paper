package dev.paper.home.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class DayPartTest {

    private fun greetingAt(hour: Int, minute: Int = 0) = DayPart.at(LocalTime.of(hour, minute)).greeting

    @Test
    fun `boundaries between parts of the day`() {
        assertEquals("Good night", greetingAt(4, 59))
        assertEquals("Good morning", greetingAt(5))
        assertEquals("Good morning", greetingAt(11, 59))
        assertEquals("Good afternoon", greetingAt(12))
        assertEquals("Good evening", greetingAt(17))
        assertEquals("Good evening", greetingAt(21, 59))
        assertEquals("Good night", greetingAt(22))
        assertEquals("Good night", greetingAt(0))
    }
}
