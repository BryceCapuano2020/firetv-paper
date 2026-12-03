package dev.paper.home.screensaver

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.withClip
import androidx.core.graphics.withScale
import dev.paper.home.sky.MINUTES_PER_DAY
import dev.paper.home.sky.SUN_TOUCHES_HORIZON
import dev.paper.home.sky.SunDay
import dev.paper.home.ui.Palette
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

class SunPathPainter(private val palette: Palette, labelTypeface: Typeface) {

    private val timeFormat = DateTimeFormatter.ofPattern("h:mm a")
    private val daylight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.focusBand.toArgb() }
    private val dayStroke = stroke(palette.inkAtRest)
    private val nightStroke = stroke(palette.hairline)
    private val horizonStroke = stroke(palette.hairline)
    private val horizonMark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.metadata.toArgb() }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = labelTypeface
        letterSpacing = .35f
        color = palette.metadata.toArgb()
    }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sunDisc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerp(palette.sunCore, palette.accent, .45f).toArgb() }
    private val moonLit = Paint(Paint.ANTI_ALIAS_FLAG)
    private val moonShade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.moonShade.toArgb() }
    private val moonOutline = stroke(palette.moonGlow)

    fun draw(canvas: Canvas, day: SunDay, now: LocalTime, moonPhase: Double, unit: Float) {
        val left = PAGE_MARGIN * unit
        val right = canvas.width - PAGE_MARGIN * unit
        val horizon = HORIZON_Y * unit
        fun x(minute: Int) = left + (right - left) * minute / MINUTES_PER_DAY
        fun y(altitude: Double) = horizon - altitude.toFloat() * HEIGHT_PER_DEGREE * unit

        val curve = Path()
        day.altitudeByMinute.forEachIndexed { minute, altitude ->
            if (minute == 0) curve.moveTo(x(minute), y(altitude)) else curve.lineTo(x(minute), y(altitude))
        }
        val daylightArea = Path(curve).apply { lineTo(right, horizon); lineTo(left, horizon); close() }
        dayStroke.strokeWidth = 2 * unit
        nightStroke.strokeWidth = 2 * unit
        horizonStroke.strokeWidth = unit

        canvas.withClip(0f, 0f, canvas.width.toFloat(), horizon) {
            drawPath(daylightArea, daylight)
            drawPath(curve, dayStroke)
        }
        canvas.withClip(0f, horizon, canvas.width.toFloat(), canvas.height.toFloat()) { drawPath(curve, nightStroke) }
        canvas.drawLine(left, horizon, right, horizon, horizonStroke)

        label.textSize = 15 * unit
        day.sunrise?.let { drawHorizonLabel(canvas, "SUNRISE", it, x(it.minuteOfDay), horizon, unit, Paint.Align.LEFT) }
        day.sunset?.let { drawHorizonLabel(canvas, "SUNSET", it, x(it.minuteOfDay), horizon, unit, Paint.Align.RIGHT) }

        val altitude = day.altitudeByMinute[now.minuteOfDay]
        val position = x(now.minuteOfDay) to y(altitude)
        if (altitude >= SUN_TOUCHES_HORIZON) drawSun(canvas, position, BODY_RADIUS * unit)
        else drawMoon(canvas, position, BODY_RADIUS * unit, moonPhase)
    }

    private fun drawHorizonLabel(canvas: Canvas, name: String, time: LocalTime, x: Float, horizon: Float, unit: Float, align: Paint.Align) {
        canvas.drawCircle(x, horizon, 3 * unit, horizonMark)
        label.textAlign = align
        canvas.drawText("$name ${timeFormat.format(time)}", x, horizon + 36 * unit, label)
    }

    private fun drawSun(canvas: Canvas, center: Pair<Float, Float>, radius: Float) {
        val (cx, cy) = center
        drawGlow(canvas, cx, cy, radius, palette.sunCore.copy(alpha = .45f))
        canvas.drawCircle(cx, cy, radius, sunDisc)
    }

    private fun drawMoon(canvas: Canvas, center: Pair<Float, Float>, radius: Float, phase: Double) {
        val (cx, cy) = center
        drawGlow(canvas, cx, cy, radius, palette.moonGlow.copy(alpha = .3f))
        canvas.drawCircle(cx, cy, radius, moonShade)
        val terminator = radius * cos(2 * PI * phase).toFloat()
        val litSide = Path().apply {
            moveTo(cx, cy - radius)
            arcTo(RectF(cx - radius, cy - radius, cx + radius, cy + radius), -90f, 180f)
            arcTo(RectF(cx - abs(terminator), cy - radius, cx + abs(terminator), cy + radius), 90f, if (terminator > 0) -180f else 180f)
            close()
        }
        moonLit.shader = RadialGradient(
            cx + radius * .3f, cy - radius * .3f, radius * 1.6f,
            palette.moonLit.toArgb(), lerp(palette.moonLit, palette.moonShade, .4f).toArgb(), Shader.TileMode.CLAMP,
        )
        canvas.withScale(if (phase > .5) -1f else 1f, 1f, cx, cy) { drawPath(litSide, moonLit) }
        moonOutline.strokeWidth = radius / 9
        canvas.drawCircle(cx, cy, radius, moonOutline)
    }

    private fun drawGlow(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Color) {
        glow.shader = RadialGradient(cx, cy, radius * 4, color.toArgb(), color.copy(alpha = 0f).toArgb(), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius * 4, glow)
    }

    private fun stroke(color: Color) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        this.color = color.toArgb()
    }

    private val LocalTime.minuteOfDay get() = toSecondOfDay() / 60

    private companion object {
        const val PAGE_MARGIN = 96f
        const val HORIZON_Y = 520f
        const val HEIGHT_PER_DEGREE = 2.6f
        const val BODY_RADIUS = 14f
    }
}
