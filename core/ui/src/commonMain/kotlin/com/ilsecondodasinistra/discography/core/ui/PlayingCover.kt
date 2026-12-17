package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.RecordSummary

/** How a list cover turns into the spinning disc. */
enum class PlayingCoverStyle {
    /** The sleeve shrinks aside, the disc slides out of it, then takes its place (with ring). */
    SlideOut,

    /** Plain cross-fade, for small thumbnails (no ring). */
    Fade,
}

/** 0 = cover, 1 = disc on the turntable; animated when [releaseId] starts or stops playing. */
@Composable
fun rememberTurntableAmount(releaseId: Long): State<Float> {
    val playing = rememberIsPlaying(releaseId)
    return animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = tween(durationMillis = 1_200, easing = FastOutSlowInEasing),
        label = "turntable",
    )
}

/**
 * A list cover that becomes the spinning disc (cover on the label) while [record] is playing.
 * [cover] draws the usual cover with the given modifier (keep shared element keys there).
 * [backdrop] fills the area behind the disc with the blurred, darkened cover (grid tiles).
 */
@Composable
fun PlayingCover(
    record: RecordSummary,
    modifier: Modifier = Modifier,
    style: PlayingCoverStyle = PlayingCoverStyle.SlideOut,
    backdrop: Boolean = false,
    cover: @Composable (Modifier) -> Unit,
) {
    // Read while drawing the ring only: it moves every second.
    val progress = rememberPlaybackProgress(record.releaseId)
    val playing = rememberIsPlaying(record.releaseId)
    val on by rememberTurntableAmount(record.releaseId)
    if (on == 0f) {
        Box(modifier) {
            cover(Modifier.fillMaxSize())
            WishlistBadge(record.releaseId, Modifier.matchParentSize())
            LiveBadge(record, Modifier.matchParentSize())
        }
        return
    }
    val slide = style == PlayingCoverStyle.SlideOut
    // First half: the sleeve moves aside and the disc comes out; second half: the disc takes over.
    val p1 = if (slide) (on / 0.5f).coerceIn(0f, 1f) else 0f
    val p2 = if (slide) ((on - 0.5f) / 0.5f).coerceIn(0f, 1f) else on
    BoxWithConstraints(modifier) {
        val size = minOf(maxWidth, maxHeight)
        if (backdrop) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = on }) {
                CatalogImage(record.cover?.thumbPath, null, Modifier.fillMaxSize().blur(24.dp))
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
            }
        }
        val discFraction = if (slide) 0.94f else 1f
        val discScale = if (slide) (if (p2 > 0f) lerp(0.6f, 1f, p2) else 0.6f) else 1f
        val discX = if (slide) (if (p2 > 0f) lerp(0.14f, 0f, p2) else lerp(-0.16f, 0.14f, p1)) else 0f
        VinylDisc(
            modifier = Modifier
                .align(Alignment.Center)
                .size(size * discFraction)
                .graphicsLayer {
                    translationX = discX * size.toPx()
                    scaleX = discScale
                    scaleY = discScale
                    alpha = if (slide) 1f else on
                },
            spinning = playing,
            label = { CatalogImage(record.cover?.thumbPath, null, Modifier.fillMaxSize()) },
        )
        if (slide && p2 > 0f) {
            PlaybackRing(
                progress = { progress.value ?: 0f },
                color = rememberCoverColors(record.cover?.path).accent,
                modifier = Modifier.align(Alignment.Center).size(size).graphicsLayer { alpha = p2 },
            )
        }
        if (on < 1f) {
            cover(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = 1f - p2
                    if (slide) {
                        val scale = lerp(1f, 0.6f, p1)
                        scaleX = scale
                        scaleY = scale
                        translationX = lerp(0f, -0.18f, p1) * size.toPx()
                    }
                },
            )
        }
    }
}
