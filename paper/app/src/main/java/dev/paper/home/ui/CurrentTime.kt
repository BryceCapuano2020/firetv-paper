package dev.paper.home.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import java.time.Clock
import java.time.ZonedDateTime

@Composable
fun currentTime(clock: Clock): State<ZonedDateTime> =
    produceState(ZonedDateTime.now(clock), clock) {
        while (true) {
            delay(MINUTE_MILLIS - clock.millis() % MINUTE_MILLIS)
            value = ZonedDateTime.now(clock)
        }
    }

private const val MINUTE_MILLIS = 60_000L
