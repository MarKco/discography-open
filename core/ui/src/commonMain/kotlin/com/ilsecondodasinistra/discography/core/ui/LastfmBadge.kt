package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_includes_lastfm
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_includes_lastfm_tap
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_excludes_lastfm_tap
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LastfmRed = Color(0xFFD51007)

/** The mark of Last.fm (the "as" ligature, a single 24 × 24 path, from the Simple Icons collection). */
private const val LASTFM_MARK =
    "M10.584 17.21l-.88-2.392s-1.43 1.594-3.573 1.594c-1.897 0-3.244-1.649-3.244-4.288 0-3.382 1.704-4.591 3.381-4.591 2.42 0 3.189 1.567 3.849 3.574l.88 2.749c.88 2.666 2.529 4.81 7.285 4.81 3.409 0 5.718-1.044 5.718-3.793 0-2.227-1.265-3.381-3.63-3.931l-1.758-.385c-1.21-.275-1.567-.77-1.567-1.595 0-.934.742-1.484 1.952-1.484 1.32 0 2.034.495 2.144 1.677l2.749-.33c-.22-2.474-1.924-3.492-4.729-3.492-2.474 0-4.893.935-4.893 3.932 0 1.87.907 3.051 3.189 3.601l1.87.44c1.402.33 1.869.907 1.869 1.704 0 1.017-.99 1.43-2.86 1.43-2.776 0-3.93-1.457-4.59-3.464l-.907-2.75c-1.155-3.573-2.997-4.893-6.653-4.893C2.144 5.333 0 7.89 0 12.233c0 4.18 2.144 6.434 5.993 6.434 3.106 0 4.591-1.457 4.591-1.457z"

/**
 * Last.fm's mark in white on its red rounded square, drawn here (no image): it marks what was heard in streaming and not put on the turntable.
 * [background] and [glyph] change the colours (a dimmed switch).
 */
@Composable
fun LastfmBadge(modifier: Modifier = Modifier, size: Dp = 16.dp, background: Color = LastfmRed, glyph: Color = Color.White) {
    val path = remember { PathParser().parsePathString(LASTFM_MARK).toPath() }
    Canvas(modifier.size(size)) {
        val box = this.size.minDimension
        drawRoundRect(background, cornerRadius = CornerRadius(box / 4))
        // The mark takes about three quarters of the square and sits in its middle.
        val scale = box * 0.76f / 24f
        val inset = (box - 24f * scale) / 2
        withTransform({
            translate(left = inset, top = inset)
            scale(scale, scale, pivot = Offset.Zero)
        }) { drawPath(path, glyph) }
    }
}

/**
 * The small mark on a card or section whose figures count the Last.fm listens too (the switch is on): the same mark as the switch, so it is clear
 * which figures include the streaming. With [onClick] it is a button: a tap leaves the streaming out of that card ([off] = it is out now, the mark
 * is grey) or brings it back.
 */
@Composable
fun StreamingIncludedMark(modifier: Modifier = Modifier, off: Boolean = false, onClick: (() -> Unit)? = null) {
    val text = stringResource(
        when {
            onClick == null -> Res.string.core_ui_includes_lastfm
            off -> Res.string.core_ui_excludes_lastfm_tap
            else -> Res.string.core_ui_includes_lastfm_tap
        },
    )
    val colors = MaterialTheme.colorScheme
    val badge = @Composable {
        if (off) LastfmBadge(size = 16.dp, background = colors.outlineVariant, glyph = colors.surface) else LastfmBadge(size = 16.dp)
    }
    if (onClick == null) {
        Box(modifier.semantics { contentDescription = text }) { badge() }
    } else {
        // 44 dp to touch, the mark inside stays 16 dp.
        Box(
            modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Switch, onClick = onClick).semantics { contentDescription = text },
            contentAlignment = Alignment.Center,
        ) { badge() }
    }
}
