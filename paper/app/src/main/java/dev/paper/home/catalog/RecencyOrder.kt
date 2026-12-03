package dev.paper.home.catalog

private val mostRecentlyOpenedFirst =
    compareByDescending<Destination> { it.lastOpened }
        .thenBy { it.label.lowercase() }

fun List<Destination>.inRecencyOrder(): List<Destination> = sortedWith(mostRecentlyOpenedFirst)
