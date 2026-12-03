package dev.paper.home.platform

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.service.dreams.DreamService
import dev.paper.home.catalog.Destination
import dev.paper.home.catalog.DestinationCatalog
import dev.paper.home.catalog.DestinationId
import dev.paper.home.catalog.UsageHistory

class AndroidAppCatalog(
    private val packageManager: PackageManager,
    private val usageHistory: UsageHistory,
    private val ownPackage: String,
) : DestinationCatalog {

    override fun destinations(): List<Destination> {
        val homeScreens = homeScreenComponents()
        val screensavers = screensaverPackages()
        val lastOpened = usageHistory.lastOpenedApps()
        return launchableEntries()
            .filterNot { it.component in homeScreens || it.packageName in screensavers || it.packageName == ownPackage }
            .distinctBy { it.packageName }
            .map { DestinationId.App(it.packageName).let { id -> Destination(id, it.label, lastOpened[id]) } }
    }

    private fun launchableEntries(): List<LaunchableEntry> =
        listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
            .flatMap { category -> packageManager.queryIntentActivities(mainIntent(category), 0) }
            .map { LaunchableEntry(it.activityComponent(), it.loadLabel(packageManager).toString()) }

    private fun homeScreenComponents(): Set<ComponentName> =
        packageManager.queryIntentActivities(mainIntent(Intent.CATEGORY_HOME), PackageManager.MATCH_ALL)
            .mapTo(HashSet()) { it.activityComponent() }

    private fun screensaverPackages(): Set<String> =
        packageManager.queryIntentServices(Intent(DreamService.SERVICE_INTERFACE), 0)
            .mapTo(HashSet()) { it.serviceInfo.packageName }

    private fun mainIntent(category: String) = Intent(Intent.ACTION_MAIN).addCategory(category)

    private fun ResolveInfo.activityComponent() = ComponentName(activityInfo.packageName, activityInfo.name)

    private class LaunchableEntry(val component: ComponentName, val label: String) {
        val packageName: String = component.packageName
    }
}
