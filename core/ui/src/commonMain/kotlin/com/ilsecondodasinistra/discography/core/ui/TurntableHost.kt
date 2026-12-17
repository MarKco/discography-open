package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_cancel
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_change_disc
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_change_done
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_change_hint
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_change_side
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_track_moved
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.TurntableChange
import org.jetbrains.compose.resources.stringResource

/**
 * What the turntable asks of the user from anywhere in the app, for a record put on by "Riconosci" (the only one whose tracks are known): while the record is
 * being turned over (or the disc changed) a bar "Gira il disco · tocca quando hai fatto" that starts the next side at once, and, after a long press on a track,
 * the message "Ora in ascolto: …" with "Annulla".
 */
@Composable
fun TurntableHost() {
    val ui = LocalNowPlaying.current
    val change by rememberTurntableChange()
    val snackbar = remember { SnackbarHostState() }
    Box(Modifier.fillMaxSize()) {
        // Above the buttons of the detail and the bar of the home.
        change?.let { FlipBar(it, ui.actions::confirmChange, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 160.dp, start = 16.dp, end = 16.dp)) }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 88.dp))
    }
    ui.movedTo?.let { title ->
        val text = stringResource(Res.string.core_ui_track_moved, title)
        val undo = stringResource(Res.string.core_ui_cancel)
        LaunchedEffect(title) {
            val result = snackbar.showSnackbar(text, actionLabel = undo, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) ui.actions.undoTrackMove() else ui.actions.clearTrackMove()
        }
    }
}

@Composable
private fun FlipBar(change: TurntableChange, onDone: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onDone,
        modifier = modifier.widthIn(max = 480.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 6.dp,
    ) {
        Row(Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Album, null, Modifier.size(28.dp))
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(if (change.disc) Res.string.core_ui_change_disc else Res.string.core_ui_change_side), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(Res.string.core_ui_change_hint, ((change.remainingMs + 999) / 1_000).toInt()),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.size(8.dp))
            Button(onClick = onDone) { Text(stringResource(Res.string.core_ui_change_done)) }
        }
    }
}
