package com.ilsecondodasinistra.discography.feature.listeningstats

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ilsecondodasinistra.discography.core.model.Trend
import com.ilsecondodasinistra.discography.core.model.TrendScale
import com.ilsecondodasinistra.discography.core.ui.charts.AreaBand
import com.ilsecondodasinistra.discography.core.ui.charts.pieColors
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Colour of each series, in the order of [Trend.series] (the rest, if any, is the muted last one). */
@Composable
internal fun Trend.seriesColors(): List<Color> = pieColors(MaterialTheme.colorScheme.primary, series.size)

/** Share bands bottom to top: the biggest series at the bottom, the rest ([others]) on top. */
@Composable
internal fun Trend.bands(othersLabel: String): List<AreaBand> {
    val colors = seriesColors()
    val totals = totals
    fun shares(values: List<Float>) = values.mapIndexed { i, v -> if (totals[i] > 0f) v / totals[i] else 0f }
    return series.mapIndexed { i, s -> AreaBand(s.label, colors[i], shares(s.values)) } +
        listOfNotNull(others?.let { AreaBand(othersLabel, MaterialTheme.colorScheme.outlineVariant, shares(it)) })
}

private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)
private val MONTH_SHORT = DateTimeFormatter.ofPattern("MMM", Locale.ITALIAN)

/**
 * Axis text of each column: the year when it changes (and at the start), then month names for months, Mondays for days,
 * the first week of each month for weeks. [detailed] = room for the month / day names (the preview only gets the years and months).
 */
internal fun Trend.ticks(detailed: Boolean): List<String?> = starts.mapIndexed { i, day ->
    val newYear = i == 0 || day.year != starts[i - 1].year
    when (scale) {
        TrendScale.Month -> if (newYear || day.monthValue == 1) "${day.year}" else if (detailed) day.format(MONTH_SHORT) else null
        TrendScale.Week -> when {
            newYear -> "${day.year}"
            day.dayOfMonth <= 7 -> day.format(MONTH_SHORT)
            else -> null
        }
        TrendScale.Day -> when {
            newYear -> "${day.year}"
            detailed && day.dayOfWeek == DayOfWeek.MONDAY -> day.format(DAY_MONTH)
            !detailed && day.dayOfWeek == DayOfWeek.MONDAY && day.dayOfMonth <= 7 -> day.format(MONTH_SHORT)
            else -> null
        }
    }
}
