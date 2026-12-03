package dev.paper.home.home

import dev.paper.home.catalog.Destination
import dev.paper.home.catalog.DestinationId
import dev.paper.home.catalog.inRecencyOrder

private const val STARTING_PIN_COUNT = 5

fun startingPins(destinations: List<Destination>): Set<DestinationId> =
    destinations.filter { it.lastOpened != null }.inRecencyOrder().take(STARTING_PIN_COUNT).map { it.id }.toSet()

fun Set<DestinationId>.toggled(destination: DestinationId): Set<DestinationId> =
    if (destination in this) this - destination else this + destination
