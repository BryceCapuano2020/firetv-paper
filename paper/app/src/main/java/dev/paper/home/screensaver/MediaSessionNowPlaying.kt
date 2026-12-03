package dev.paper.home.screensaver

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import dev.paper.home.platform.NowPlayingListener

class MediaSessionNowPlaying(context: Context, private val onChange: (NowPlaying?) -> Unit) {

    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val accessGrantedTo = ComponentName(context, NowPlayingListener::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var followed: List<MediaController> = emptyList()
    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { follow(it.orEmpty()) }
    private val sessionChanged = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
    }

    fun start() {
        runCatching {
            sessionManager.addOnActiveSessionsChangedListener(sessionsChanged, accessGrantedTo, handler)
            follow(sessionManager.getActiveSessions(accessGrantedTo))
        }
    }

    fun stop() {
        sessionManager.removeOnActiveSessionsChangedListener(sessionsChanged)
        follow(emptyList())
    }

    private fun follow(sessions: List<MediaController>) {
        followed.forEach { it.unregisterCallback(sessionChanged) }
        followed = sessions
        followed.forEach { it.registerCallback(sessionChanged, handler) }
        publish()
    }

    private fun publish() = onChange(followed.firstNotNullOfOrNull { it.songPlaying() })

    private fun MediaController.songPlaying(): NowPlaying? {
        val state = playbackState?.takeIf { it.state == PlaybackState.STATE_PLAYING } ?: return null
        val song = metadata ?: return null
        val title = song.getString(MediaMetadata.METADATA_KEY_TITLE) ?: return null
        val duration = song.getLong(MediaMetadata.METADATA_KEY_DURATION)
        val progress = if (duration > 0) SongProgress(state.position, state.lastPositionUpdateTime, state.playbackSpeed, duration) else null
        return NowPlaying(title, song.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(), progress)
    }
}
