package dev.paper.home.sky

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

data class Place(val latitude: Double, val longitude: Double)

data class SunDay(val altitudeByMinute: List<Double>, val sunrise: LocalTime?, val sunset: LocalTime?)

const val MINUTES_PER_DAY = 1440
const val SUN_TOUCHES_HORIZON = -0.833

fun sunDay(date: LocalDate, zone: ZoneId, place: Place): SunDay {
    val altitudes = (0..MINUTES_PER_DAY).map { minute ->
        sunAltitude(date.atStartOfDay().plusMinutes(minute.toLong()).atZone(zone).toInstant(), place)
    }
    fun firstMinuteWhere(crosses: (before: Double, after: Double) -> Boolean) = (1..MINUTES_PER_DAY)
        .firstOrNull { crosses(altitudes[it - 1], altitudes[it]) }
        ?.let { LocalTime.MIN.plusMinutes(it.toLong()) }
    return SunDay(
        altitudeByMinute = altitudes,
        sunrise = firstMinuteWhere { before, after -> before < SUN_TOUCHES_HORIZON && after >= SUN_TOUCHES_HORIZON },
        sunset = firstMinuteWhere { before, after -> before >= SUN_TOUCHES_HORIZON && after < SUN_TOUCHES_HORIZON },
    )
}

private fun sunAltitude(at: Instant, place: Place): Double {
    val centuries = (at.toEpochMilli() / MILLIS_PER_DAY + UNIX_EPOCH_JULIAN_DAY - J2000_JULIAN_DAY) / DAYS_PER_CENTURY
    val meanLongitude = radians((280.46646 + centuries * 36000.76983).mod(360.0))
    val meanAnomaly = radians(357.52911 + centuries * 35999.05029)
    val eccentricity = 0.016708634 - centuries * 0.000042037
    val equationOfCenter = radians(sin(meanAnomaly) * 1.914602 + sin(2 * meanAnomaly) * 0.019993)
    val obliquity = radians(23.439 - centuries * 0.013)
    val declination = asin(sin(obliquity) * sin(meanLongitude + equationOfCenter))
    val y = tan(obliquity / 2).pow(2)
    val equationOfTimeMinutes = 4 * degrees(
        y * sin(2 * meanLongitude) - 2 * eccentricity * sin(meanAnomaly) +
            4 * eccentricity * y * sin(meanAnomaly) * cos(2 * meanLongitude),
    )
    val solarMinutes = at.toEpochMilli().mod(MILLIS_PER_DAY.toLong()) / 60_000.0 + equationOfTimeMinutes + 4 * place.longitude
    val hourAngle = radians(solarMinutes / 4 - 180)
    val latitude = radians(place.latitude)
    return degrees(asin(sin(latitude) * sin(declination) + cos(latitude) * cos(declination) * cos(hourAngle)))
}

private fun radians(degrees: Double) = Math.toRadians(degrees)
private fun degrees(radians: Double) = Math.toDegrees(radians)

private const val MILLIS_PER_DAY = 86_400_000.0
private const val UNIX_EPOCH_JULIAN_DAY = 2440587.5
private const val J2000_JULIAN_DAY = 2451545.0
private const val DAYS_PER_CENTURY = 36525.0
