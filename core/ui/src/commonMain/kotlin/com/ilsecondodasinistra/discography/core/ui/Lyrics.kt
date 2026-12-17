package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** What a track has: [text] = sung lyrics ([synced] = with times), [notes] = Genius notes (also for a track without lyrics, instrumentals included). */
data class TrackLyricsInfo(val text: Boolean, val synced: Boolean, val notes: Boolean, val translated: Boolean = false)

/** What a record's page needs to link to the lyrics: which tracks have some and how to open them. Provided at the root (null = no lyrics in this build). */
interface LyricsLinks {
    /** What each track of [releaseId] has, by position ("A1", "B3"); a track with neither lyrics nor notes has no entry. */
    suspend fun info(releaseId: Long): Map<String, TrackLyricsInfo>

    /** Opens the lyrics of the track at [position] of the record [recordKey], or the whole album when [position] is null. */
    fun open(recordKey: String, position: String?)
}

val LocalLyrics = staticCompositionLocalOf<LyricsLinks?> { null }

/** Hides the system bars (edge to edge) while [enabled] and shown; they come back when it ends. A no-op on the desktop. */
@Composable
expect fun ImmersiveSystemBars(enabled: Boolean)

/** Keeps the screen on while [enabled] and shown (following lyrics while the record plays). A no-op where the screen never turns off. */
@Composable
expect fun KeepScreenOn(enabled: Boolean)
