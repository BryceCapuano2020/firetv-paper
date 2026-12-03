package dev.paper.home.screensaver

import org.junit.Assert.assertEquals
import org.junit.Test

class SongProgressTest {

    private val fourMinuteSong = SongProgress(positionMillis = 60_000, measuredAtMillis = 1_000, speed = 1f, durationMillis = 240_000)

    @Test
    fun `progress moves on from the last measured position`() {
        assertEquals(.25f, fourMinuteSong.fractionAt(1_000), 1e-4f)
        assertEquals(.5f, fourMinuteSong.fractionAt(61_000), 1e-4f)
    }

    @Test
    fun `progress stays between start and end`() {
        assertEquals(1f, fourMinuteSong.fractionAt(1_000_000), 0f)
        assertEquals(0f, fourMinuteSong.copy(positionMillis = -5_000, measuredAtMillis = 0).fractionAt(0), 0f)
    }
}
