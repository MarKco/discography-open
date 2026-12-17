package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val monthName = DateTimeFormatter.ofPattern("MMM", Locale.ITALIAN)

/**
 * GitHub-style calendar of the last [weeks] weeks (columns Monday→Sunday), opened on the
 * current week. Cell intensity grows with the day's listens.
 */
@Composable
fun CalendarHeatmap(
    daily: Map<LocalDate, Float>,
    today: LocalDate,
    color: Color,
    modifier: Modifier = Modifier,
    weeks: Int = 53,
    cell: Dp = 14.dp,
    onDayClick: (LocalDate) -> Unit = {},
) {
    val firstMonday = remember(today, weeks) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks((weeks - 1).toLong())
    }
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    Row(modifier.horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(weeks) { w ->
            val monday = firstMonday.plusWeeks(w.toLong())
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // Month name on the first week that contains the 1st of a month.
                val first = (0..6).map { monday.plusDays(it.toLong()) }.firstOrNull { it.dayOfMonth == 1 }
                Box(Modifier.width(cell).height(16.dp)) {
                    if (first != null || w == 0) {
                        Text(
                            (first ?: monday).format(monthName),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true),
                        )
                    }
                }
                repeat(7) { d ->
                    val day = monday.plusDays(d.toLong())
                    if (day > today) {
                        Spacer(Modifier.size(cell))
                    } else {
                        val value = daily[day] ?: 0f
                        Box(
                            Modifier
                                .size(cell)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    when {
                                        value <= 0f -> empty
                                        value < 1f -> color.copy(alpha = 0.35f)
                                        value < 2f -> color.copy(alpha = 0.6f)
                                        value < 3f -> color.copy(alpha = 0.8f)
                                        else -> color
                                    },
                                )
                                .then(if (value > 0f) Modifier.clickable { onDayClick(day) } else Modifier),
                        )
                    }
                }
            }
        }
    }
}
