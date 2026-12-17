package com.ilsecondodasinistra.discography.core.designsystem.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.layout.fillMaxSize as fill

/**
 * A 33 rpm record drawn on canvas. [label] is shown on the center label (e.g. the cover),
 * [spinning] rotates it at 33⅓ rpm, starting and stopping smoothly like a turntable. [rotationDegrees] is added on top;
 * it is read while drawing, so a moving value doesn't recompose the disc.
 */
@Composable
fun VinylDisc(
    modifier: Modifier = Modifier,
    labelColor: Color = Color(0xFFFF6B4A),
    spinning: Boolean = false,
    rotationDegrees: () -> Float = { 0f },
    label: (@Composable () -> Unit)? = null,
) {
    // Turntable motor: 33⅓ rpm (one turn every 1.8 s), with a soft start and a slow stop.
    val speed = animateFloatAsState(
        targetValue = if (spinning) 1f else 0f,
        animationSpec = tween(if (spinning) 900 else 1_600, easing = FastOutSlowInEasing),
        label = "vinylSpeed",
    )
    val spin = remember { mutableFloatStateOf(0f) }
    // Only whether it turns is read here: the speed itself changes every frame while the motor starts or stops.
    val moving by remember { derivedStateOf { speed.value > 0f } }
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { frame ->
                spin.floatValue = (spin.floatValue + (frame - last) / 1_000_000f * 360f / 1_800f * speed.value) % 360f
                last = frame
            }
        }
    }
    Box(
        modifier.aspectRatio(1f).graphicsLayer { rotationZ = spin.floatValue + rotationDegrees() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFF2A2730),
                    0.6f to Color(0xFF141218),
                    1f to Color(0xFF050506),
                    center = center - Offset(radius * 0.1f, radius * 0.2f),
                    radius = radius * 1.1f,
                ),
                radius = radius,
            )
            val grooveStart = radius * 0.42f
            val grooves = 14
            repeat(grooves) { i ->
                val r = grooveStart + (radius * 0.94f - grooveStart) * i / (grooves - 1)
                drawCircle(
                    color = Color.White.copy(alpha = if (i % 3 == 0) 0.16f else 0.07f),
                    radius = r,
                    style = Stroke(width = radius * 0.006f),
                )
            }
            // Light reflection: two opposite soft wedges.
            rotate(-55f) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0f to Color.Transparent,
                        0.06f to Color.White.copy(alpha = 0.14f),
                        0.12f to Color.Transparent,
                        0.5f to Color.Transparent,
                        0.56f to Color.White.copy(alpha = 0.14f),
                        0.62f to Color.Transparent,
                        1f to Color.Transparent,
                        center = center,
                    ),
                    radius = radius * 0.97f,
                )
            }
            drawCircle(Color.White.copy(alpha = 0.22f), radius = radius * 0.995f, style = Stroke(radius * 0.01f))
            if (label == null) {
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFFFB347), labelColor, Color(0xFFD6336C)),
                        start = center - Offset(radius * 0.35f, radius * 0.35f),
                        end = center + Offset(radius * 0.35f, radius * 0.35f),
                    ),
                    radius = radius * 0.36f,
                )
            }
        }
        if (label != null) {
            Box(Modifier.fillMaxWidth(0.72f).aspectRatio(1f).clip(CircleShape)) { label() }
        }
        Canvas(Modifier.fill()) {
            drawCircle(Color(0xFF0E0B12), radius = size.minDimension * 0.02f)
        }
    }
}
