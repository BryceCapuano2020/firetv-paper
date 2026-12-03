package dev.paper.home.home

import java.time.LocalTime

enum class DayPart(val greeting: String, private val startsAtHour: Int) {
    Morning("Good morning", 5),
    Afternoon("Good afternoon", 12),
    Evening("Good evening", 17),
    Night("Good night", 22);

    companion object {
        fun at(time: LocalTime): DayPart = entries.lastOrNull { time.hour >= it.startsAtHour } ?: Night
    }
}
