package dev.paper.home

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import dev.paper.home.catalog.Destination
import dev.paper.home.catalog.DestinationId
import dev.paper.home.catalog.Navigator
import dev.paper.home.catalog.PaperPreferences
import dev.paper.home.home.HomeStateFactory
import dev.paper.home.home.startingPins
import dev.paper.home.home.toggled
import dev.paper.home.platform.AndroidAppCatalog
import dev.paper.home.platform.AndroidInputCatalog
import dev.paper.home.platform.AndroidNavigator
import dev.paper.home.platform.AndroidUsageHistory
import dev.paper.home.platform.paperPreferences
import dev.paper.home.ui.LucideIcons
import dev.paper.home.ui.PaperApp
import dev.paper.home.ui.PaperDark
import dev.paper.home.ui.PaperLight
import dev.paper.home.ui.QuickAction
import dev.paper.home.ui.currentTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Clock
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val clock = Clock.systemDefaultZone()
    private val homeStateFactory = HomeStateFactory(Locale.getDefault())
    private val navigator: Navigator by lazy { AndroidNavigator(this) }
    private val preferences: PaperPreferences by lazy { paperPreferences() }
    private val catalogs by lazy {
        listOf(
            AndroidAppCatalog(
                packageManager = packageManager,
                usageHistory = AndroidUsageHistory(
                    usageStats = getSystemService(UsageStatsManager::class.java),
                    appOps = getSystemService(AppOpsManager::class.java),
                    ownPackage = packageName,
                    clock = clock,
                ),
                ownPackage = packageName,
            ),
            AndroidInputCatalog(this),
        )
    }

    private var timesShown by mutableIntStateOf(0)
    private var homePresses by mutableIntStateOf(0)
    private var pins by mutableStateOf<Set<DestinationId>?>(null)
    private var isDark by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pins = preferences.pins
        isDark = preferences.isDark
        val quickActions = listOf(
            QuickAction("Theme", LucideIcons.sunMoon) { isDark = !isDark; preferences.isDark = isDark },
            QuickAction("Switch", LucideIcons.arrowLeftRight, navigator::switchLauncher),
            QuickAction("Settings", LucideIcons.settings, navigator::openSettings),
            QuickAction("Wi-Fi", LucideIcons.wifi, navigator::openWifiSettings),
            QuickAction("Clock", LucideIcons.sunset, navigator::startScreensaver),
        )
        setContent {
            val loadedDestinations by produceState<List<Destination>?>(null, timesShown) {
                value = withContext(Dispatchers.IO) { catalogs.flatMap { it.destinations() } }
            }
            val destinations = loadedDestinations ?: return@setContent
            LaunchedEffect(destinations) { if (pins == null) savePins(startingPins(destinations)) }
            val now by currentTime(clock)
            key(homePresses) {
                PaperApp(
                    state = homeStateFactory.create(destinations, pins.orEmpty(), now),
                    palette = if (isDark) PaperDark else PaperLight,
                    quickActions = quickActions,
                    onOpen = navigator::open,
                    onTogglePin = { savePins(pins.orEmpty().toggled(it)) },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homePresses++
    }

    override fun onResume() {
        super.onResume()
        timesShown++
    }

    private fun savePins(updated: Set<DestinationId>) {
        pins = updated
        preferences.pins = updated
    }
}
