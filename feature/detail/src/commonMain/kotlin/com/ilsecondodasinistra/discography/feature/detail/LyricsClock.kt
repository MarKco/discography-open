package com.ilsecondodasinistra.discography.feature.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * The position in the song the lyrics follow. Nothing hears the record: the user starts it by hand when the track starts ([start]), or tells
 * where they are by tapping a line ([seek]). It runs on the frame clock, so it only ticks while the screen shows.
 */
@Stable
class LyricsClock {
    var running by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    private var baseMs = 0L
    private var baseFrame = -1L

    fun start(from: Long = positionMs) {
        seek(from)
        running = true
    }

    fun pause() {
        running = false
    }

    fun seek(ms: Long) {
        baseMs = ms.coerceAtLeast(0)
        baseFrame = -1L
        positionMs = baseMs
    }

    internal fun onFrame(frameMillis: Long) {
        if (baseFrame < 0) baseFrame = frameMillis
        positionMs = baseMs + (frameMillis - baseFrame)
    }
}

@Composable
fun rememberLyricsClock(): LyricsClock {
    val clock = remember { LyricsClock() }
    LaunchedEffect(clock, clock.running) {
        if (!clock.running) return@LaunchedEffect
        while (true) androidx.compose.runtime.withFrameMillis(clock::onFrame)
    }
    return clock
}
