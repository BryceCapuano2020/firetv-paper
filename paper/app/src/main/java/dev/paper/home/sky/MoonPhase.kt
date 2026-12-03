package dev.paper.home.sky

import java.time.Instant

fun moonPhase(at: Instant): Double = ((at.toEpochMilli() - KNOWN_NEW_MOON_MILLIS) / SYNODIC_MONTH_MILLIS).mod(1.0)

private const val KNOWN_NEW_MOON_MILLIS = 947_182_440_000L
private const val SYNODIC_MONTH_MILLIS = 29.530588853 * 86_400_000
