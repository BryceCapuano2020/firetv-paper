package dev.paper.home.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class DestinationIdTest {

    @Test
    fun `an app key is its bare package name`() {
        assertEquals("com.spotify.tv.android", DestinationId.App("com.spotify.tv.android").key)
        assertEquals(DestinationId.App("com.spotify.tv.android"), DestinationId.fromKey("com.spotify.tv.android"))
    }

    @Test
    fun `an input survives the round trip through its key`() {
        val hdmi1 = DestinationId.Input("com.mediatek.tis/.HdmiInputService/HW2")
        assertEquals(hdmi1, DestinationId.fromKey(hdmi1.key))
    }
}
