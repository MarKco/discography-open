package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 10 × 10 grid where each square is 1 %: [share] (0..1) fills squares row by row from the top-left, the
 * square at the edge is filled in proportion (so a share under 1 % is still visible). A share above 0
 * always shows something.
 */
@Composable
fun WaffleChart(share: Float, color: Color, emptyColor: Color, modifier: Modifier = Modifier) {
    val squares = (share.coerceIn(0f, 1f) * 100f)
    Canvas(modifier.fillMaxWidth().aspectRatio(1f)) {
        val gap = 3.dp.toPx()
        val cell = (size.minDimension - gap * 9) / 10f
        val radius = CornerRadius(cell * 0.18f)
        for (index in 0 until 100) {
            val col = index % 10
            val row = index / 10
            val origin = Offset(col * (cell + gap), row * (cell + gap))
            drawRoundRect(emptyColor, origin, Size(cell, cell), radius)
            val filled = (squares - index).coerceIn(0f, 1f)
            if (filled > 0f) drawRoundRect(color, origin, Size(cell * filled, cell), radius)
        }
    }
}
