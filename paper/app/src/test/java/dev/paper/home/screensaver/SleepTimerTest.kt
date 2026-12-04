package dev.paper.home.screensaver

import org.junit.Assert.assertEquals
import org.junit.Test

class SleepTimerTest {

    private class FakeSleepTimeout(override var millis: Long) : SleepTimeout

    @Test
    fun `a playing song turns the sleep timer off until it stops`() {
        val setting = FakeSleepTimeout(millis = 600_000)
        val timer = SleepTimer(setting)
        timer.hold()
        assertEquals(-1L, setting.millis)
        timer.release()
        assertEquals(600_000L, setting.millis)
    }

    @Test
    fun `a timer left off goes back to the stock fourteen minutes`() {
        val setting = FakeSleepTimeout(millis = -1)
        SleepTimer(setting).release()
        assertEquals(840_000L, setting.millis)
    }
}
