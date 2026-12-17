package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.LocalHazeState
import com.ilsecondodasinistra.discography.core.designsystem.component.glass
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_path_from_here
import dev.chrisbanes.haze.HazeState
import org.jetbrains.compose.resources.stringResource

/** Opens a listening path that starts from a record ([startFrom] = release id); provided at the root, so no page threads a callback. */
class PathLinks(val startFrom: (releaseId: Long) -> Unit)

val LocalPathLinks = staticCompositionLocalOf<PathLinks?> { null }

/** "Percorso da qui": a round glass button (detail top bar). Nothing is drawn without [LocalPathLinks]. */
@Composable
fun PathFromHereButton(releaseId: Long, modifier: Modifier = Modifier, haze: HazeState? = LocalHazeState.current) {
    val links = LocalPathLinks.current ?: return
    val playing = rememberIsPlaying(releaseId)
    FilledTonalIconButton(
        onClick = { links.startFrom(releaseId) },
        modifier = modifier.size(44.dp).clip(CircleShape).glass(haze, blur = !playing),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (haze != null) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Icon(Icons.Rounded.Route, contentDescription = stringResource(Res.string.core_ui_path_from_here), tint = MaterialTheme.colorScheme.onSurface)
    }
}
