package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_timing_sheet_hour
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_timing_sheet_cell
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_timing_heatmap
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_timing_few
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_timing_clock
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_timing
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.ListeningTiming
import com.ilsecondodasinistra.discography.core.model.StatsPeriod
import com.ilsecondodasinistra.discography.core.model.timingThreshold
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.TimingHint
import com.ilsecondodasinistra.discography.core.ui.WeekdayColumns
import com.ilsecondodasinistra.discography.core.ui.cellDetail
import com.ilsecondodasinistra.discography.core.ui.formatListenWeight
import com.ilsecondodasinistra.discography.core.ui.fullLabel
import com.ilsecondodasinistra.discography.core.ui.hourDetail
import com.ilsecondodasinistra.discography.core.ui.shortLabel
import com.ilsecondodasinistra.discography.core.ui.timingHint
import com.ilsecondodasinistra.discography.core.ui.charts.TimingClock
import com.ilsecondodasinistra.discography.core.ui.charts.TimingHeatmap
import java.time.DayOfWeek

private const val ID = "timing"

/**
 * "Quando ascolti": weekday × hour of the listens in the period, as a heatmap or a clock with the weekdays (the choice is
 * remembered like the radar charts). Starts folded; [open] shows the records behind a tapped cell, hour or day.
 */
@Composable
internal fun TimingCard(timing: ListeningTiming, period: StatsPeriod, open: (String, DayOfWeek?, IntRange?) -> Unit) {
    val ui = LocalNowPlaying.current
    val scope = rememberCoroutineScope()
    val clock = "stats.$ID" in ui.radarCards
    val threshold = period.timingThreshold()
    Card(ID, stringResource(Res.string.feature_listeningstats_timing), defaultCollapsed = true) {
        if (timing.total < threshold) {
            Text(
                stringResource(Res.string.feature_listeningstats_timing_few, formatListenWeight(timing.total), threshold),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Card
        }
        TimingHint(timingHint(timing, mine = false))
        val labels = listOf(false to Res.string.feature_listeningstats_timing_heatmap, true to Res.string.feature_listeningstats_timing_clock)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, (isClock, label) ->
                SegmentedButton(
                    selected = isClock == clock,
                    onClick = { ui.actions.setCardRadar("stats.$ID", isClock) },
                    shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                ) { Text(stringResource(label)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        val accent = MaterialTheme.colorScheme.primary
        if (clock) {
            TimingClock(
                hours = timing.hours(null),
                color = accent,
                detail = { hour, value -> hourDetail(hour, value) },
                onHourClick = { hour -> scope.launch { open(getString(Res.string.feature_listeningstats_timing_sheet_hour, hour), null, hour..hour) } },
            )
            Spacer(Modifier.height(20.dp))
            WeekdayColumns(timing, accent, onDayClick = { day -> open(day.fullLabel(), day, null) })
        } else {
            TimingHeatmap(
                timing = timing,
                color = accent,
                dayLabel = { it.shortLabel() },
                detail = { day, hour, value -> cellDetail(day, hour, value) },
                onCellClick = { day, hour -> scope.launch { open(getString(Res.string.feature_listeningstats_timing_sheet_cell, day.fullLabel(), hour), day, hour..hour) } },
            )
        }
    }
}
