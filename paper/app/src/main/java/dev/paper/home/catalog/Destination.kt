package dev.paper.home.catalog

import java.time.Instant

sealed interface DestinationId {
    val key: String

    data class App(val packageName: String) : DestinationId {
        override val key get() = packageName
    }

    data class Input(val inputId: String) : DestinationId {
        override val key get() = INPUT_KEY_PREFIX + inputId
    }

    companion object {
        fun fromKey(key: String): DestinationId =
            if (key.startsWith(INPUT_KEY_PREFIX)) Input(key.removePrefix(INPUT_KEY_PREFIX)) else App(key)
    }
}

data class Destination(val id: DestinationId, val label: String, val lastOpened: Instant?)

private const val INPUT_KEY_PREFIX = "input:"
