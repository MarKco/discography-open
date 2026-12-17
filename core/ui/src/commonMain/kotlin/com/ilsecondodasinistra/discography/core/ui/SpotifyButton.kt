package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.ic_spotify
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_open_spotify
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import java.net.URLEncoder
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.model.RecordSummary

/**
 * Opens a Spotify search for "artist title": the Spotify app when installed (it handles
 * open.spotify.com links), the browser otherwise. Hidden unless enabled in the settings.
 * With the auto-play setting it also does "Metti su" first (unless this record is already on).
 */
@Composable
fun SpotifyButton(record: RecordSummary, modifier: Modifier = Modifier) {
    if (!LocalNowPlaying.current.spotifyButton) return
    val open = rememberUrlOpener()
    val ui = LocalNowPlaying.current
    val playing by rememberPlaybackProgress(record.releaseId)
    val play = rememberPlayAction(onStarted = { open(spotifySearchUrl(record)) })
    val onClick = {
        // Already on the turntable: don't restart the session, just open Spotify.
        if (ui.spotifyAutoPlay && playing == null) play(record.key) else open(spotifySearchUrl(record))
    }
    SmallFloatingActionButton(onClick = onClick, modifier = modifier) {
        Icon(
            painterResource(Res.drawable.ic_spotify),
            contentDescription = stringResource(Res.string.core_ui_open_spotify),
            tint = Color.Unspecified,
        )
    }
}

/** `https://open.spotify.com/search/<artist title>`: the Spotify app handles these links when installed. */
internal fun spotifySearchUrl(record: RecordSummary): String =
    "https://open.spotify.com/search/" + URLEncoder.encode("${record.artist} ${record.title}", "UTF-8").replace("+", "%20")
