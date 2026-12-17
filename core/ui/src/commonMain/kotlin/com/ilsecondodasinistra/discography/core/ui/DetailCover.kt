package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_cover_of
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.Record
import kotlinx.coroutines.flow.collectLatest

@Composable
internal fun Backdrop(record: Record, colors: CoverColors) {
    Box(Modifier.fillMaxSize().background(colors.backdrop)) {
        CatalogImage(
            path = record.summary.cover?.thumbPath,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .graphicsLayer {
                    alpha = 0.55f
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                // Fade the blurred cover out at the bottom: no hard edge when scrolling.
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(0.5f to Color.Black, 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .blur(48.dp),
        )
        val background = MaterialTheme.colorScheme.background
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to background.copy(alpha = 0.15f),
                    0.45f to colors.backdrop.copy(alpha = 0.85f),
                    1f to background,
                ),
            ),
        )
    }
}

/**
 * The sleeve with the record half pulled out: the vinyl slides and spins in once. When the
 * record is on the turntable the disc moves to the center, the sleeve fades away and the disc
 * spins with a progress ring around it.
 *
 * [slide] (0..1, how far the entry has got) is kept by the caller, above the list: this cover sits in a lazy item, which is
 * dropped when it scrolls away, and the entry must not play again when it comes back. Everything that moves is read while
 * placing or drawing, never here: the cover would recompose every frame (and every second, with the clock of the ring).
 */
@Composable
internal fun CoverWithVinyl(
    record: Record,
    colors: CoverColors,
    coverSharedKey: String?,
    onImageClick: (Int) -> Unit,
    slide: Animatable<Float, AnimationVector1D>,
    modifier: Modifier,
    playingShift: Dp = 0.dp,
    retractor: DiscRetractor? = null,
) {
    val cover = record.summary.cover
    val playing = rememberIsPlaying(record.summary.releaseId)
    LaunchedEffect(slide) {
        if (slide.value < 1f) slide.animateTo(1f, tween(durationMillis = 900, delayMillis = 350, easing = FastOutSlowInEasing))
    }
    val on = animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
        label = "onTurntable",
    )
    val onTurntable by remember { derivedStateOf { on.value > 0.5f } }
    val ringShown by remember { derivedStateOf { on.value > 0f } }
    // The ring moves smoothly between the ticks of the clock. Animated here and not with animateFloatAsState, whose target
    // would have to be read while composing.
    val progress by rememberUpdatedState(rememberPlaybackProgress(record.summary.releaseId))
    val shownProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        var first = true
        snapshotFlow { progress.value ?: 0f }.collectLatest {
            if (first) shownProgress.snapTo(it) else shownProgress.animateTo(it, tween(900))
            first = false
        }
    }
    // How far the disc is out of the sleeve: the entry animation, taken back when leaving (not while it is on the turntable).
    val navExit = rememberNavExitProgress(retractor)
    val out = { slide.value * (1f - maxOf(retractor?.progress?.value ?: 0f, navExit()) * (1f - on.value)) }
    SideEffect { retractor?.discOut = { !playing && slide.value > 0.02f } }
    BoxWithConstraints(modifier.aspectRatio(1f)) {
        val size = maxWidth
        VinylDisc(
            modifier = Modifier
                .size(size * 0.94f)
                .align(Alignment.CenterStart)
                .offset {
                    val pulledOut = size * 0.03f + size * 0.2f * out()
                    IntOffset((pulledOut + (size * 0.03f + playingShift - pulledOut) * on.value).roundToPx(), 0)
                }
                .graphicsLayer { alpha = out().coerceAtLeast(on.value).coerceAtLeast(0.001f) }
                .clickable(enabled = onTurntable && record.images.isNotEmpty()) { onImageClick(0) },
            spinning = playing,
            rotationDegrees = { 200f * out() },
            label = {
                CatalogImage(cover?.thumbPath, null, Modifier.fillMaxSize())
            },
        )
        if (ringShown) {
            PlaybackRing(
                progress = { shownProgress.value },
                color = colors.accent,
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset((playingShift * on.value).roundToPx(), 0) }
                    .graphicsLayer { alpha = on.value },
            )
        }
        val shape = RoundedCornerShape(6.dp)
        RecordCover(
            cover = cover,
            contentDescription = stringResource(Res.string.core_ui_cover_of, record.summary.title),
            modifier = Modifier
                .fillMaxSize()
                .then(if (coverSharedKey != null) Modifier.sharedCover(coverSharedKey) else Modifier)
                .graphicsLayer {
                    // The sleeve fades and shrinks a little, revealing the disc behind it.
                    val fade = ((on.value - 0.15f) / 0.6f).coerceIn(0f, 1f)
                    alpha = 1f - fade
                    scaleX = 1f - 0.08f * fade
                    scaleY = 1f - 0.08f * fade
                }
                // Modifier.shadow with an elevation that follows the turntable, set while drawing.
                .graphicsLayer {
                    shadowElevation = (24 * (1f - on.value)).dp.toPx()
                    this.shape = shape
                    clip = true
                    ambientShadowColor = colors.accent
                    spotShadowColor = Color.Black
                }
                .clip(shape)
                .clickable(enabled = !onTurntable && record.images.isNotEmpty()) { onImageClick(0) },
        )
    }
}
