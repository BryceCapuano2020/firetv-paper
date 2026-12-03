package dev.paper.home.sky

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

class SkyTest {

    private val sanFrancisco = Place(37.7749, -122.4194)
    private val pacific = ZoneId.of("America/Los_Angeles")

    @Test
    fun `summer solstice in San Francisco`() {
        val day = sunDay(LocalDate.of(2024, 6, 20), pacific, sanFrancisco)
        assertWithinMinutes(LocalTime.of(5, 48), day.sunrise)
        assertWithinMinutes(LocalTime.of(20, 34), day.sunset)
    }

    @Test
    fun `winter solstice in San Francisco`() {
        val day = sunDay(LocalDate.of(2024, 12, 21), pacific, sanFrancisco)
        assertWithinMinutes(LocalTime.of(7, 21), day.sunrise)
        assertWithinMinutes(LocalTime.of(16, 54), day.sunset)
    }

    @Test
    fun `moon phase is half at a known full moon and zero at a known new moon`() {
        assertEquals(.5, moonPhase(Instant.parse("2024-12-15T09:02:00Z")), .02)
        val newMoon = moonPhase(Instant.parse("2024-12-01T06:21:00Z"))
        assertEquals(0.0, minOf(newMoon, 1 - newMoon), .02)
    }

    private fun assertWithinMinutes(expected: LocalTime, actual: LocalTime?) {
        val minutesOff = abs(Duration.between(expected, actual).toMinutes())
        assertTrue("expected $expected, got $actual", minutesOff <= 3)
    }
}
