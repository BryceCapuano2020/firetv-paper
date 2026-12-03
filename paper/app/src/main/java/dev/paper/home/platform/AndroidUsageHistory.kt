package dev.paper.home.platform

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.os.Process
import dev.paper.home.catalog.DestinationId
import dev.paper.home.catalog.UsageHistory
import java.time.Clock
import java.time.Duration
import java.time.Instant

class AndroidUsageHistory(
    private val usageStats: UsageStatsManager,
    private val appOps: AppOpsManager,
    private val ownPackage: String,
    private val clock: Clock,
    private val lookback: Duration = Duration.ofDays(60),
) : UsageHistory {

    override fun lastOpenedApps(): Map<DestinationId.App, Instant> {
        if (!hasUsageAccess()) return emptyMap()
        val end = clock.instant()
        val events = usageStats.queryEvents(end.minus(lookback).toEpochMilli(), end.toEpochMilli())
        val latestForegroundTimes = HashMap<DestinationId.App, Instant>()
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                latestForegroundTimes[DestinationId.App(event.packageName)] = Instant.ofEpochMilli(event.timeStamp)
            }
        }
        return latestForegroundTimes
    }

    private fun hasUsageAccess(): Boolean =
        appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ownPackage) ==
            AppOpsManager.MODE_ALLOWED
}
