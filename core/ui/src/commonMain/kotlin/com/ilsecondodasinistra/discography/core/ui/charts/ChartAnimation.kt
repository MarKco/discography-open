package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.PI
import kotlin.math.atan2

/** 0 → 1 in 700 ms the first time a chart is shown: every chart grows in the same way. */
@Composable
internal fun rememberGrowth(label: String): State<Float> {
    var grown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { grown = true }
    return animateFloatAsState(if (grown) 1f else 0f, tween(700), label = label)
}

/** How far round (0..1) the point ([dx], [dy]) from the center is: 0 at 12 o'clock, clockwise (donut, clock). */
internal fun clockwiseTurn(dx: Float, dy: Float): Float =
    (atan2(dx, -dy) / (2 * PI)).let { if (it < 0) it + 1 else it }.toFloat()
