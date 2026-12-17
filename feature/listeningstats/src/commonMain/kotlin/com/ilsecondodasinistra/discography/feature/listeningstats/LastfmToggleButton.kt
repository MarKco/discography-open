package com.ilsecondodasinistra.discography.feature.listeningstats

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.ui.LastfmBadge
import com.ilsecondodasinistra.discography.core.ui.LastfmRed
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_off
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_on
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_toggle
import org.jetbrains.compose.resources.stringResource

/**
 * The switch that adds the streaming listens of Last.fm to the statistics: Last.fm's mark on its red square (drawn here, no image), lit while on and dimmed while off;
 * the mark breathes while the history is being read.
 */
@Composable
internal fun LastfmToggleButton(toggle: LastfmToggle, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.feature_listeningstats_lastfm_toggle)
    val state = stringResource(if (toggle.enabled) Res.string.feature_listeningstats_lastfm_on else Res.string.feature_listeningstats_lastfm_off)
    Box(
        modifier
            .size(44.dp)
            .toggleable(value = toggle.enabled, role = Role.Switch, onValueChange = onToggle)
            .semantics { contentDescription = label; stateDescription = state },
        contentAlignment = Alignment.Center,
    ) {
        val background = if (toggle.enabled) LastfmRed else MaterialTheme.colorScheme.surfaceContainerHighest
        val glyph = if (toggle.enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        // While the history is being read the mark itself breathes (no ring around it).
        if (toggle.loading) PulsingBadge(background, glyph) else LastfmBadge(size = 32.dp, background = background, glyph = glyph)
    }
}

/** The badge fading and swelling a little, over and over; the animation only exists while it is on screen (no frames spent when nothing loads). */
@Composable
private fun PulsingBadge(background: Color, glyph: Color) {
    val pulse = rememberInfiniteTransition(label = "lastfm-loading").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    LastfmBadge(
        modifier = Modifier.graphicsLayer {
            // Read here, in the draw phase: the page does not recompose at every frame.
            val t = pulse.value
            alpha = 0.45f + 0.55f * t
            scaleX = 0.86f + 0.14f * t
            scaleY = 0.86f + 0.14f * t
        },
        size = 32.dp,
        background = background,
        glyph = glyph,
    )
}
