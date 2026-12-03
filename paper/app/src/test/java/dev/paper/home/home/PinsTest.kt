package dev.paper.home.home

import dev.paper.home.catalog.Destination
import dev.paper.home.catalog.DestinationId
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class PinsTest {

    private fun opened(label: String, minute: Int?) =
        Destination(DestinationId.App(label), label, minute?.let { Instant.ofEpochSecond(it * 60L) })

    @Test
    fun `starting pins are the most recently opened apps, never opened ones excluded`() {
        val apps = (1..7).map { opened("app$it", it) } + opened("never", null)
        assertEquals(listOf("app7", "app6", "app5", "app4", "app3"), startingPins(apps).map { it.key })
    }

    @Test
    fun `toggling pins and unpins`() {
        val hdmi1 = DestinationId.Input("hdmi/HW2")
        assertEquals(setOf(hdmi1), emptySet<DestinationId>().toggled(hdmi1))
        assertEquals(emptySet<DestinationId>(), setOf(hdmi1).toggled(hdmi1))
    }
}
