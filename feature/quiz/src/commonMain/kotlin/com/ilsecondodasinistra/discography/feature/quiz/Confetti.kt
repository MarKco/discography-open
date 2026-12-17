package com.ilsecondodasinistra.discography.feature.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin
import kotlin.random.Random

private class Piece(val x: Float, val speed: Float, val size: Float, val phase: Float, val spin: Float, val color: Color)

/** A short rain of paper for a perfect round: pieces fall once from the top, swaying and turning, and are gone after about three seconds. */
@Composable
internal fun Confetti(modifier: Modifier = Modifier) {
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.secondary, Color(0xFFE8A33D), Color(0xFFD9577A))
    val pieces = remember {
        val random = Random(7)
        List(70) { Piece(random.nextFloat(), 0.6f + random.nextFloat() * 0.6f, 10f + random.nextFloat() * 14f, random.nextFloat() * 6.28f, random.nextFloat() * 360f, colors[random.nextInt(colors.size)]) }
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(3200, easing = LinearEasing)) }
    if (progress.value >= 1f) return
    Canvas(modifier) {
        pieces.forEach { p ->
            // Each piece starts above the top, at its own pace; the fall ends below the bottom.
            val t = (progress.value * 1.5f * p.speed - 0.15f)
            if (t < 0f || t > 1.2f) return@forEach
            val x = p.x * size.width + sin(p.phase + t * 9f) * 28f
            val y = -p.size + t * (size.height + 2 * p.size)
            rotate(p.spin + t * 540f, pivot = Offset(x, y)) {
                drawRect(p.color, Offset(x - p.size / 2, y - p.size / 4), Size(p.size, p.size / 2))
            }
        }
    }
}
