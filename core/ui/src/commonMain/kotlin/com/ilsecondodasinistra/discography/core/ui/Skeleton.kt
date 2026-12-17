package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** A grey block that pulses gently where figures still being computed will go. The pulse is read while drawing only. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.small) {
    val pulse = rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier.clip(shape).drawBehind { drawRect(color, alpha = pulse.value) })
}

/** The body of a card whose figures are still being computed: a few bars of different lengths. */
@Composable
fun SkeletonRows(rows: Int = 5) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(rows) { i -> SkeletonBlock(Modifier.fillMaxWidth(if (i % 2 == 0) 1f else 0.7f).height(18.dp)) }
    }
}

/** A statistics page before its first figures: the summary tiles and a few cards, pulsing. */
@Composable
fun StatsPageSkeleton() {
    Column(Modifier.padding(horizontal = 16.dp)) {
        repeat(2) {
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { SkeletonBlock(Modifier.weight(1f).height(96.dp), MaterialTheme.shapes.large) }
            }
        }
        repeat(3) { SkeletonBlock(Modifier.padding(top = 16.dp).fillMaxWidth().height(220.dp), MaterialTheme.shapes.large) }
    }
}
