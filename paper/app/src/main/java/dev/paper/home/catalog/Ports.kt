package dev.paper.home.catalog

import java.time.Instant

fun interface DestinationCatalog {
    fun destinations(): List<Destination>
}

fun interface UsageHistory {
    fun lastOpenedApps(): Map<DestinationId.App, Instant>
}

interface Navigator {
    fun open(destination: DestinationId)
    fun openSettings()
    fun openWifiSettings()
    fun switchLauncher()
    fun startScreensaver()
}

interface PaperPreferences {
    var pins: Set<DestinationId>?
    var isDark: Boolean
}
