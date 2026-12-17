package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_stop_remaining
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_stop
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_play_record
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_play
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.RecordSummary

/**
 * "Metti su" / "Interrompi · −23:10" for [record]. Putting a record on replaces the one that
 * was playing. [compact] is a small icon-only button (Random, next to its own FAB).
 */
@Composable
fun NowPlayingFab(record: RecordSummary, modifier: Modifier = Modifier, compact: Boolean = false) {
    val ui = LocalNowPlaying.current
    val play = rememberPlayAction()
    val playing = rememberIsPlaying(record.releaseId)
    val onClick = { if (playing) ui.actions.stop() else play(record.key) }
    if (compact) {
        SmallFloatingActionButton(onClick = onClick, modifier = modifier) {
            Icon(
                if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(if (playing) Res.string.core_ui_stop else Res.string.core_ui_play_record),
            )
        }
    } else {
        val remaining by rememberRemainingMs(ui.nowPlaying?.takeIf { playing })
        ExtendedFloatingActionButton(
            onClick = onClick,
            icon = { VinylDisc(Modifier.size(28.dp), spinning = playing) },
            text = {
                AnimatedContent(playing, label = "fabText") { on ->
                    Text(
                        if (on) stringResource(Res.string.core_ui_stop_remaining, formatRemaining(remaining))
                        else stringResource(Res.string.core_ui_play),
                    )
                }
            },
            modifier = modifier,
        )
    }
}
