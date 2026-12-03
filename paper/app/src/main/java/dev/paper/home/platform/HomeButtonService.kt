package dev.paper.home.platform

import android.accessibilityservice.AccessibilityService
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import dev.paper.home.MainActivity
import java.time.Duration

class HomeButtonService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var amazonHomeIsFrontmost = false
    private val openPaperIfAmazonHomeStillFrontmost = Runnable { if (amazonHomeIsFrontmost) openPaper() }

    override fun onServiceConnected() {
        if (lastResumedActivity(lookback = Duration.ofHours(1)).isAmazonHome()) openPaper()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val launcherScreen = event.className?.toString()
        if (launcherScreen?.startsWith(AMAZON_LAUNCHER_SCREENS) != true) return
        amazonHomeIsFrontmost = launcherScreen.isAmazonHome()
        when {
            !amazonHomeIsFrontmost -> handler.removeCallbacks(openPaperIfAmazonHomeStillFrontmost)
            !handler.hasCallbacks(openPaperIfAmazonHomeStillFrontmost) ->
                handler.postDelayed(openPaperIfAmazonHomeStillFrontmost, SETTLE_MILLIS)
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun openPaper() = startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    private fun lastResumedActivity(lookback: Duration): String? {
        val now = System.currentTimeMillis()
        val events = getSystemService(UsageStatsManager::class.java).queryEvents(now - lookback.toMillis(), now)
        val event = UsageEvents.Event()
        var lastResumed: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) lastResumed = event.className
        }
        return lastResumed
    }

    private fun String?.isAmazonHome() = this?.startsWith(AMAZON_HOME_SCREEN) == true

    private companion object {
        const val AMAZON_LAUNCHER_SCREENS = "com.amazon.tv.launcher."
        const val AMAZON_HOME_SCREEN = "com.amazon.tv.launcher.ui.HomeActivity"
        const val SETTLE_MILLIS = 500L
    }
}
