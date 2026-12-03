package dev.paper.home.home

import dev.paper.home.catalog.Destination
import dev.paper.home.catalog.DestinationId
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

class HomeStateFactoryTest {

    private val factory = HomeStateFactory(Locale.US)
    private val tuesdayEvening = ZonedDateTime.of(2026, 11, 24, 18, 5, 0, 0, ZoneOffset.UTC)

    private val netflix = app("Netflix", "2026-11-24T10:00:00Z")
    private val youTube = app("YouTube", "2026-11-24T17:00:00Z")
    private val appleTv = app("Apple TV")
    private val luna = app("Amazon Luna", "2026-11-24T17:30:00Z")
    private val apps = listOf(netflix, youTube, appleTv, luna)

    private fun app(label: String, openedAt: String? = null) =
        Destination(DestinationId.App("pkg.$label"), label, openedAt?.let(Instant::parse))

    private fun stateWithPins(vararg pinned: Destination) =
        factory.create(apps, pinned.mapTo(HashSet()) { it.id }, tuesdayEvening)

    @Test
    fun `home shows only pinned apps, most recently opened first, never opened last`() {
        val titles = stateWithPins(netflix, youTube, appleTv).pinned.map { it.title }
        assertEquals(listOf("YouTube", "Netflix", "Apple TV"), titles)
    }

    @Test
    fun `all apps are alphabetical and mark which are pinned`() {
        val allApps = stateWithPins(netflix).everything
        assertEquals(listOf("Amazon Luna", "Apple TV", "Netflix", "YouTube"), allApps.map { it.title })
        assertEquals(listOf(false, false, true, false), allApps.map { it.isPinned })
    }

    @Test
    fun `header shows greeting, time and upper case date`() {
        val state = stateWithPins()
        assertEquals("Good evening", state.greeting)
        assertEquals("6:05 PM", state.time)
        assertEquals("TUE 24 NOV", state.date)
    }
}
