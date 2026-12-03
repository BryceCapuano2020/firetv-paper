package dev.paper.home.platform

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dev.paper.home.catalog.DestinationId
import dev.paper.home.catalog.PaperPreferences

class SharedPaperPreferences(private val store: SharedPreferences) : PaperPreferences {

    override var pins: Set<DestinationId>?
        get() = store.getStringSet(PINS, null)?.map(DestinationId::fromKey)?.toSet()
        set(value) = store.edit { putStringSet(PINS, value?.map { it.key }?.toSet()) }

    override var isDark: Boolean
        get() = store.getBoolean(DARK, false)
        set(value) = store.edit { putBoolean(DARK, value) }

    private companion object {
        const val PINS = "pins"
        const val DARK = "dark"
    }
}

fun Context.paperPreferences() = SharedPaperPreferences(getSharedPreferences("paper", Context.MODE_PRIVATE))
