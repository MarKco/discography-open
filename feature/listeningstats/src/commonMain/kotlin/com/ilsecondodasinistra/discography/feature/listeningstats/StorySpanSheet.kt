package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_choose
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_choose_text
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_months
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_everything
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_by_year
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_custom
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_custom_ok
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_custom_cancel
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_custom_title
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.StorySpan
import com.ilsecondodasinistra.discography.core.model.VinylStory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.jetbrains.compose.resources.stringResource

/** Which time to tell: the last months, everything, a year or two dates. What has no listen on the turntable can't be chosen. [days] = the days that have some, oldest first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StorySpanSheet(days: List<LocalDate>, today: LocalDate, onPick: (StorySpan) -> Unit, onDismiss: () -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    if (picking) {
        StoryDates(days.firstOrNull() ?: today, today, days, onPick) { picking = false }
        return
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(stringResource(Res.string.feature_listeningstats_story_choose), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(Res.string.feature_listeningstats_story_choose_text),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            val spans = StorySpan.MONTHS.map { StorySpan.LastMonths(it) to stringResource(Res.string.feature_listeningstats_story_months, it) } +
                (StorySpan.Everything to stringResource(Res.string.feature_listeningstats_story_everything))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                spans.forEach { (span, label) ->
                    AssistChip(onClick = { onPick(span) }, label = { Text(label) }, enabled = VinylStory.hasStory(days, span, today))
                }
                AssistChip(
                    onClick = { picking = true },
                    label = { Text(stringResource(Res.string.feature_listeningstats_story_custom)) },
                    leadingIcon = { Icon(Icons.Rounded.DateRange, null) },
                )
            }
            Text(stringResource(Res.string.feature_listeningstats_story_by_year), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                days.map { it.year }.distinct().sortedDescending().forEach { year ->
                    AssistChip(onClick = { onPick(StorySpan.Year(year)) }, label = { Text("$year") })
                }
            }
        }
    }
}

/** Two dates between the first listen and today; one alone is that day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoryDates(first: LocalDate, today: LocalDate, days: List<LocalDate>, onPick: (StorySpan) -> Unit, onCancel: () -> Unit) {
    val selectable = remember(first, today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis.toDay() in first..today
            override fun isSelectableYear(year: Int): Boolean = year in first.year..today.year
        }
    }
    val state = rememberDateRangePickerState(
        initialDisplayedMonthMillis = today.withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = first.year..today.year,
        selectableDates = selectable,
    )
    val from = state.selectedStartDateMillis?.toDay()
    val span = from?.let { StorySpan.Between(it, state.selectedEndDateMillis?.toDay() ?: it) }
    DatePickerDialog(
        onDismissRequest = onCancel,
        confirmButton = {
            TextButton(onClick = { span?.let(onPick) }, enabled = span != null && VinylStory.hasStory(days, span, today)) {
                Text(stringResource(Res.string.feature_listeningstats_story_custom_ok))
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(Res.string.feature_listeningstats_story_custom_cancel)) } },
    ) {
        DateRangePicker(
            state = state,
            modifier = Modifier.weight(1f),
            title = { Text(stringResource(Res.string.feature_listeningstats_story_custom_title), Modifier.padding(start = 24.dp, top = 16.dp), style = MaterialTheme.typography.labelLarge) },
            // The library's own headline is too wide for a phone and wraps in the middle of a date.
            headline = {
                val to = state.selectedEndDateMillis?.toDay()
                Text(
                    if (from == null) "…" else if (to == null) rangeText(from, from) else rangeText(from, to),
                    Modifier.padding(start = 24.dp, bottom = 12.dp), style = MaterialTheme.typography.titleLarge,
                )
            },
        )
    }
}

/** The picker counts days as midnights in UTC. */
private fun Long.toDay(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
