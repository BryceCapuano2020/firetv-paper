package dev.paper.home.screensaver

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.dreams.DreamService
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import androidx.compose.ui.graphics.toArgb
import dev.paper.home.R
import dev.paper.home.platform.SecureSleepTimeout
import dev.paper.home.platform.paperPreferences
import dev.paper.home.sky.Place
import dev.paper.home.sky.SunDay
import dev.paper.home.sky.moonPhase
import dev.paper.home.sky.sunDay
import dev.paper.home.ui.Palette
import dev.paper.home.ui.PaperDark
import dev.paper.home.ui.PaperLight
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ClockDream : DreamService() {

    private var nowPlaying: MediaSessionNowPlaying? = null
    private val sleepTimer by lazy { SleepTimer(SecureSleepTimeout(contentResolver)) }
    private val handler = Handler(Looper.getMainLooper())
    private val releaseSleepTimer = Runnable { sleepTimer.release() }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isFullscreen = true
        val clockView = ClockView(this, if (paperPreferences().isDark) PaperDark else PaperLight, SAN_FRANCISCO, Clock.systemDefaultZone())
        setContentView(clockView)
        nowPlaying = MediaSessionNowPlaying(this) { song ->
            clockView.song = song
            handler.removeCallbacks(releaseSleepTimer)
            if (song != null) sleepTimer.hold() else handler.postDelayed(releaseSleepTimer, SONG_GAP_MILLIS)
        }.also { it.start() }
    }

    override fun onDetachedFromWindow() {
        nowPlaying?.stop()
        handler.removeCallbacks(releaseSleepTimer)
        sleepTimer.release()
        super.onDetachedFromWindow()
    }

    private companion object {
        val SAN_FRANCISCO = Place(latitude = 37.7749, longitude = -122.4194)
        const val SONG_GAP_MILLIS = 60_000L
    }
}

private class ClockView(context: Context, private val palette: Palette, private val place: Place, private val clock: Clock) : View(context) {

    var song: NowPlaying? = null
        set(value) {
            field = value
            invalidate()
        }

    private val timeFormat = DateTimeFormatter.ofPattern("h:mm a")
    private val dateFormat = DateTimeFormatter.ofPattern("EEE d MMM")
    private val plexMono = resources.getFont(R.font.plex_mono_regular)
    private val sunPath = SunPathPainter(palette, plexMono)
    private var today: Pair<LocalDate, SunDay>? = null
    private val redraw = Runnable { invalidate() }
    private val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = resources.getFont(R.font.newsreader)
        fontVariationSettings = "'wght' 500, 'opsz' 36"
        color = palette.ink.toArgb()
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = plexMono
        letterSpacing = .35f
        color = palette.metadata.toArgb()
    }

    override fun onDraw(canvas: Canvas) {
        val now = ZonedDateTime.now(clock)
        val unit = width / 1920f
        canvas.drawColor(palette.page.toArgb())
        sunPath.draw(canvas, sunDayFor(now), now.toLocalTime(), moonPhase(now.toInstant()), unit)
        headlinePaint.textSize = 46 * unit
        captionPaint.textSize = 15 * unit
        drawCorner(canvas, timeFormat.format(now), dateFormat.format(now), 96 * unit, Paint.Align.LEFT, unit)
        val progress = song?.progress
        song?.let { drawCorner(canvas, it.title, it.artist, width - 96 * unit, Paint.Align.RIGHT, unit) }
        progress?.let { drawProgress(canvas, it.fractionAt(SystemClock.elapsedRealtime()), width - 96 * unit, unit) }
        val untilNextMinute = MINUTE_MILLIS - now.toInstant().toEpochMilli() % MINUTE_MILLIS
        removeCallbacks(redraw)
        postDelayed(redraw, if (progress != null) minOf(SECOND_MILLIS, untilNextMinute) else untilNextMinute)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(redraw)
        super.onDetachedFromWindow()
    }

    private fun drawProgress(canvas: Canvas, fraction: Float, right: Float, unit: Float) {
        val left = right - PROGRESS_WIDTH * unit
        val y = height - PROGRESS_BASELINE * unit
        progressPaint.strokeWidth = 2 * unit
        progressPaint.color = palette.hairline.toArgb()
        canvas.drawLine(left, y, right, y, progressPaint)
        progressPaint.color = palette.inkAtRest.toArgb()
        canvas.drawLine(left, y, left + (right - left) * fraction, y, progressPaint)
    }

    private fun drawCorner(canvas: Canvas, headline: String, caption: String, x: Float, align: Paint.Align, unit: Float) {
        val maxWidth = width * CORNER_WIDTH_SHARE
        headlinePaint.textAlign = align
        captionPaint.textAlign = align
        canvas.drawText(fitted(headline, headlinePaint, maxWidth), x, height - 112 * unit, headlinePaint)
        canvas.drawText(fitted(caption.uppercase(Locale.getDefault()), captionPaint, maxWidth), x, height - 80 * unit, captionPaint)
    }

    private fun fitted(text: String, paint: TextPaint, maxWidth: Float) =
        TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()

    private fun sunDayFor(now: ZonedDateTime): SunDay {
        val cached = today?.takeIf { it.first == now.toLocalDate() }?.second
        return cached ?: sunDay(now.toLocalDate(), now.zone, place).also { today = now.toLocalDate() to it }
    }

    private companion object {
        const val MINUTE_MILLIS = 60_000L
        const val SECOND_MILLIS = 1_000L
        const val CORNER_WIDTH_SHARE = .4f
        const val PROGRESS_WIDTH = 240f
        const val PROGRESS_BASELINE = 58f
    }
}
