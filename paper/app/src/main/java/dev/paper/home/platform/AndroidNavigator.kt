package dev.paper.home.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.provider.Settings
import dev.paper.home.catalog.DestinationId
import dev.paper.home.catalog.Navigator

class AndroidNavigator(private val context: Context) : Navigator {

    private val packageManager = context.packageManager

    override fun open(destination: DestinationId) {
        start(
            when (destination) {
                is DestinationId.App -> packageManager.getLeanbackLaunchIntentForPackage(destination.packageName)
                    ?: packageManager.getLaunchIntentForPackage(destination.packageName)
                is DestinationId.Input -> InputActivity.intent(context, destination.inputId)
            },
        )
    }

    override fun openSettings() {
        if (!start(Intent(Intent.ACTION_MAIN).setComponent(FIRE_TV_MAIN_SETTINGS))) start(Intent(Settings.ACTION_SETTINGS))
    }

    override fun openWifiSettings() {
        start(Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    override fun startScreensaver() {
        start(Intent().setComponent(SCREENSAVER_STARTER))
    }

    override fun switchLauncher() {
        val otherHomeScreens = packageManager
            .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            .map { it.activityInfo }
            .filter { it.packageName != context.packageName }
        val preferred = otherHomeScreens.firstOrNull { it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
            ?: otherHomeScreens.firstOrNull()
            ?: return
        start(Intent(Intent.ACTION_MAIN).setComponent(ComponentName(preferred.packageName, preferred.name)))
    }

    private fun start(intent: Intent?): Boolean =
        intent != null && runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

    private companion object {
        val FIRE_TV_MAIN_SETTINGS = ComponentName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity")
        val SCREENSAVER_STARTER = ComponentName("com.android.systemui", "com.android.systemui.Somnambulator")
    }
}
