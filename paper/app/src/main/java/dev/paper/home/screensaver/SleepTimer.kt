package dev.paper.home.screensaver

interface SleepTimeout {
    var millis: Long
}

class SleepTimer(private val timeout: SleepTimeout) {

    private val idleMillis = timeout.millis.takeIf { it > 0 } ?: STOCK_SLEEP_MILLIS

    fun hold() {
        timeout.millis = NEVER
    }

    fun release() {
        timeout.millis = idleMillis
    }

    private companion object {
        const val NEVER = -1L
        const val STOCK_SLEEP_MILLIS = 14 * 60_000L
    }
}
