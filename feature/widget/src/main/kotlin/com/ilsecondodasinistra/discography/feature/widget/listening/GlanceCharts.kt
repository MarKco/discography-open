package com.ilsecondodasinistra.discography.feature.widget.listening

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Columns with labels below; [highlight] is drawn in the primary color, the others lighter.
 * Glance allows at most 10 children per row: columns go in chunks of 8.
 */
@Composable
internal fun GlanceColumns(values: List<Pair<String, Float>>, highlight: Int, width: Dp, height: Dp) {
    val max = values.maxOfOrNull { it.second }?.coerceAtLeast(1f) ?: 1f
    val columnWidth = width / values.size.coerceAtLeast(1)
    val label = 13.dp
    Row(verticalAlignment = Alignment.Bottom) {
        values.withIndex().chunked(8).forEach { chunk ->
            Row(verticalAlignment = Alignment.Bottom) {
                chunk.forEach { (index, entry) ->
                    Column(GlanceModifier.width(columnWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            GlanceModifier
                                .width(columnWidth - 4.dp)
                                .height((height - label) * (entry.second / max).coerceAtLeast(0.03f))
                                .cornerRadius(4.dp)
                                .background(if (index == highlight) GlanceTheme.colors.primary else GlanceTheme.colors.secondary),
                        ) {}
                        WidgetText(entry.first, size = 9.sp, color = GlanceTheme.colors.onSurfaceVariant, modifier = GlanceModifier.height(label))
                    }
                }
            }
        }
    }
}

/**
 * GitHub-style weeks (Monday→Sunday) ending with the current one, drawn into a bitmap: one Glance
 * view per day would exceed the widget's view limit. Colors are the system's dynamic palette.
 */
internal fun calendarBitmap(context: Context, daily: Map<LocalDate, Float>, today: LocalDate, weeks: Int, cell: Dp): Bitmap {
    val density = context.resources.displayMetrics.density
    val cellPx = cell.value * density
    val gap = 2 * density
    val bitmap = Bitmap.createBitmap(
        (weeks * (cellPx + gap)).toInt().coerceAtLeast(1),
        (7 * (cellPx + gap)).toInt().coerceAtLeast(1),
        Bitmap.Config.ARGB_8888,
    )
    val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val empty = context.getColor(if (night) android.R.color.system_neutral2_700 else android.R.color.system_neutral2_100)
    val levels = listOf(
        if (night) android.R.color.system_accent1_700 else android.R.color.system_accent1_200,
        if (night) android.R.color.system_accent1_400 else android.R.color.system_accent1_400,
        if (night) android.R.color.system_accent1_200 else android.R.color.system_accent1_600,
    ).map(context::getColor)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val firstMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks((weeks - 1).toLong())
    for (w in 0 until weeks) {
        for (d in 0 until 7) {
            val day = firstMonday.plusWeeks(w.toLong()).plusDays(d.toLong())
            if (day > today) continue
            val value = daily[day] ?: 0f
            paint.color = when {
                value <= 0f -> empty
                value < 1f -> levels[0]
                value < 2f -> levels[1]
                else -> levels[2]
            }
            val x = w * (cellPx + gap)
            val y = d * (cellPx + gap)
            canvas.drawRoundRect(RectF(x, y, x + cellPx, y + cellPx), 2 * density, 2 * density, paint)
        }
    }
    return bitmap
}
