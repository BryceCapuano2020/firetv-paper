package dev.paper.home.home

import dev.paper.home.catalog.DestinationId

data class HomeState(
    val greeting: String,
    val time: String,
    val date: String,
    val pinned: List<Entry>,
    val everything: List<Entry>,
)

data class Entry(val id: DestinationId, val title: String, val isPinned: Boolean)
