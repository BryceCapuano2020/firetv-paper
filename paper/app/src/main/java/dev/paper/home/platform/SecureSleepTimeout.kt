package dev.paper.home.platform

import android.content.ContentResolver
import android.provider.Settings
import dev.paper.home.screensaver.SleepTimeout

class SecureSleepTimeout(private val resolver: ContentResolver) : SleepTimeout {
    override var millis: Long
        get() = Settings.Secure.getLong(resolver, SLEEP_TIMEOUT, -1)
        set(value) {
            runCatching { Settings.Secure.putLong(resolver, SLEEP_TIMEOUT, value) }
        }

    private companion object {
        const val SLEEP_TIMEOUT = "sleep_timeout"
    }
}
