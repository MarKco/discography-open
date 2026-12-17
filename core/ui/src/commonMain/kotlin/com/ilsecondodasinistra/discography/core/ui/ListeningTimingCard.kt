package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_parts
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_part_phrase
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_part_name
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_part_hours
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_on_day
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_hour_detail
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_hint_record
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_hint_all
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_days
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_day_detail
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timing_cell_detail
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.DayPart
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.model.ListeningTiming
import com.ilsecondodasinistra.discography.core.model.RECORD_TIMING_THRESHOLD
import com.ilsecondodasinistra.discography.core.model.totalWeight
import com.ilsecondodasinistra.discography.core.ui.charts.ChartColumn
import com.ilsecondodasinistra.discography.core.ui.charts.ColumnChart
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

private val italian = Locale.ITALIAN

/** "lun", "mar"… */
fun DayOfWeek.shortLabel(): String = getDisplayName(TextStyle.SHORT, italian).replaceFirstChar { it.uppercase() }

/** "Lunedì", "Martedì"… */
fun DayOfWeek.fullLabel(): String = getDisplayName(TextStyle.FULL, italian).replaceFirstChar { it.uppercase() }

/** "Sera". */
@Composable
fun DayPart.title(): String = stringArrayResource(Res.array.core_ui_timing_part_name)[ordinal]

/** "Sera · 18–22". */
@Composable
fun DayPart.titleWithHours(): String = stringResource(Res.string.core_ui_timing_part_hours, title(), from, to)

/** "Ore 21 · 3 ascolti". */
@Composable
fun hourDetail(hour: Int, value: Float): String =
    stringResource(Res.string.core_ui_timing_hour_detail, hour, listenCountText(value))

/** "Domenica, ore 21 · 3 ascolti". */
@Composable
fun cellDetail(day: DayOfWeek, hour: Int, value: Float): String =
    stringResource(Res.string.core_ui_timing_cell_detail, day.fullLabel(), hour, listenCountText(value))

/** "Domenica · 12 ascolti". */
@Composable
fun dayDetail(day: DayOfWeek, value: Float): String =
    stringResource(Res.string.core_ui_timing_day_detail, day.fullLabel(), listenCountText(value))

/**
 * "Lo ascolti soprattutto la domenica di sera" ([mine] = this record, otherwise "Ascolti soprattutto…"); null when the
 * user turned the hints off or there is nothing to say.
 */
@Composable
fun timingHint(timing: ListeningTiming, mine: Boolean): String? {
    if (!LocalNowPlaying.current.timingHints) return null
    val day = timing.busiestDay ?: return null
    val part = timing.busiestPart(day) ?: return null
    return stringResource(
        if (mine) Res.string.core_ui_timing_hint_record else Res.string.core_ui_timing_hint_all,
        stringArrayResource(Res.array.core_ui_timing_on_day)[day.ordinal],
        stringArrayResource(Res.array.core_ui_timing_part_phrase)[part.ordinal],
    )
}

/** The hint as a line above the charts. */
@Composable
fun TimingHint(text: String?) {
    if (text == null) return
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 16.dp),
    )
}

/** Seven columns, Monday to Sunday. */
@Composable
fun WeekdayColumns(timing: ListeningTiming, color: Color, modifier: Modifier = Modifier, onDayClick: ((DayOfWeek) -> Unit)? = null) {
    val columns = DayOfWeek.entries.map { ChartColumn(it.shortLabel(), timing.day(it), dayDetail(it, timing.day(it))) }
    ColumnChart(
        columns = columns,
        color = color,
        modifier = modifier,
        columnWidth = 36.dp,
        startAtEnd = false,
        onColumnClick = onDayClick?.let { click -> { index -> click(DayOfWeek.entries[index]) } },
    )
}

/** The five parts of the day; tapping one calls [onPartClick]. */
@Composable
fun DayPartColumns(timing: ListeningTiming, color: Color, modifier: Modifier = Modifier, onPartClick: (DayPart) -> Unit) {
    val columns = DayPart.entries.map {
        ChartColumn(it.title(), timing.part(it), "${it.titleWithHours()} · ${listenCountText(timing.part(it))}")
    }
    ColumnChart(
        columns = columns,
        color = color,
        modifier = modifier,
        columnWidth = 62.dp,
        startAtEnd = false,
        onColumnClick = { onPartClick(DayPart.entries[it]) },
    )
}

/** The hours inside one part of the day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPartSheet(part: DayPart, timing: ListeningTiming, color: Color, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp)) {
            Text(part.titleWithHours(), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            ColumnChart(
                columns = part.hours.map { ChartColumn("$it", timing.hour(it), hourDetail(it, timing.hour(it))) },
                color = color,
                columnWidth = 40.dp,
                startAtEnd = false,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * "Quando lo ascolti" in the record detail: the part of the day and the weekday of its listens. It appears once the
 * record has [RECORD_TIMING_THRESHOLD] listens.
 */
@Composable
internal fun RecordTimingCard(listens: List<Listen>, colors: CoverColors) {
    if (listens.totalWeight() < RECORD_TIMING_THRESHOLD) return
    val zone = ZoneId.systemDefault()
    val timing = remember(listens) { ListeningTiming.of(listens, zone) }
    var part by remember { mutableStateOf<DayPart?>(null) }
    CollapsibleCard("detail.timing", stringResource(Res.string.core_ui_timing_title), titleColor = colors.accent) {
        TimingHint(timingHint(timing, mine = true))
        Text(stringResource(Res.string.core_ui_timing_parts), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        DayPartColumns(timing, colors.accent) { part = it }
        Spacer(Modifier.height(20.dp))
        Text(stringResource(Res.string.core_ui_timing_days), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        WeekdayColumns(timing, colors.accent)
    }
    part?.let { DayPartSheet(it, timing, colors.accent) { part = null } }
}
