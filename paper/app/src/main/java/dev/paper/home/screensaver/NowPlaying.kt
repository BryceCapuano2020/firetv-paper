package dev.paper.home.screensaver

data class NowPlaying(val title: String, val artist: String, val progress: SongProgress?)

data class SongProgress(val positionMillis: Long, val measuredAtMillis: Long, val speed: Float, val durationMillis: Long) {
    fun fractionAt(nowMillis: Long): Float {
        val position = positionMillis + (nowMillis - measuredAtMillis) * speed
        return (position / durationMillis).coerceIn(0f, 1f)
    }
}
