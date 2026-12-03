package dev.paper.home.home

import dev.paper.home.catalog.Destination
import dev.paper.home.catalog.DestinationId
import dev.paper.home.catalog.inRecencyOrder
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class HomeStateFactory(private val locale: Locale) {

    private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", locale)
    private val dateFormat = DateTimeFormatter.ofPattern("EEE d MMM", locale)

    fun create(destinations: List<Destination>, pins: Set<DestinationId>, now: ZonedDateTime): HomeState {
        fun entry(destination: Destination) = Entry(destination.id, destination.label, destination.id in pins)
        return HomeState(
            greeting = DayPart.at(now.toLocalTime()).greeting,
            time = now.format(timeFormat),
            date = now.format(dateFormat).uppercase(locale),
            pinned = destinations.inRecencyOrder().filter { it.id in pins }.map(::entry),
            everything = destinations.sortedBy { it.label.lowercase() }.map(::entry),
        )
    }
}
