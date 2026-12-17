package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Three bars that dance, the way a player marks the song it is playing. The heights are read while drawing, so nothing recomposes
 * as they move. [description] is what a screen reader says.
 */
@Composable
fun TrackEqualizer(color: Color, description: String, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    val transition = rememberInfiniteTransition(label = "equalizer")
    // Each bar has its own period so they never move together.
    val bars = listOf(620, 480, 760).mapIndexed { index, period ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = period
                    0.25f at 0 using LinearEasing
                    (if (index == 1) 1f else 0.85f) at period / 2 using LinearEasing
                    0.25f at period using LinearEasing
                },
                RepeatMode.Restart,
            ),
            label = "bar$index",
        )
    }
    Canvas(modifier.size(size).semantics { contentDescription = description }) {
        val gap = this.size.width * 0.12f
        val barWidth = (this.size.width - gap * 2) / 3f
        bars.forEachIndexed { index, bar ->
            val height = this.size.height * bar.value
            drawRoundRect(
                color,
                topLeft = Offset(index * (barWidth + gap), this.size.height - height),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}
