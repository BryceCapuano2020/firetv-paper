package dev.paper.home.platform

import android.content.Context
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import dev.paper.home.catalog.Destination
import dev.paper.home.catalog.DestinationCatalog
import dev.paper.home.catalog.DestinationId

class AndroidInputCatalog(private val context: Context) : DestinationCatalog {

    override fun destinations(): List<Destination> =
        context.getSystemService(TvInputManager::class.java)?.tvInputList.orEmpty()
            .filter { it.type == TvInputInfo.TYPE_HDMI && it.parentId == null }
            .map { Destination(DestinationId.Input(it.id), it.label(), lastOpened = null) }

    private fun TvInputInfo.label(): String = (loadCustomLabel(context) ?: loadLabel(context)).toString()
}
