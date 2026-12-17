package com.ilsecondodasinistra.discography.feature.overview

import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_value_total
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_value_missing
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_value_detail
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_value_average
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_records
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_tracks
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_top_decade
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_top_artist
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_shortest
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_oldest
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_newest
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_most_tracks
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_minutes
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_longest
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_rec_decade_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_open_artist
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_never_title
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_cov_never_show
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_cov_listened_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_cov_listened
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_cov_days_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_cov_days_none
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_cov_days
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credited_separation
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import com.ilsecondodasinistra.discography.core.ui.StatValueRow
import com.ilsecondodasinistra.discography.core.ui.SegmentedChoice
import com.ilsecondodasinistra.discography.core.ui.MutedText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.DecadeValue
import com.ilsecondodasinistra.discography.core.model.DecadeValues
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.formatEuro
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.charts.ChartColumn
import com.ilsecondodasinistra.discography.core.ui.charts.ColumnChart

@Composable
internal fun RecordsCard(records: com.ilsecondodasinistra.discography.core.model.OverviewRecords, onRecordClick: (String) -> Unit) {
    fun minutes(ms: Long) = (ms / 60_000).toInt()
    val entries = listOfNotNull(
        records.longest?.let { Triple(Res.string.feature_overview_rec_longest, it, Res.string.feature_overview_rec_minutes) },
        records.shortest?.let { Triple(Res.string.feature_overview_rec_shortest, it, Res.string.feature_overview_rec_minutes) },
        records.oldest?.let { Triple(Res.string.feature_overview_rec_oldest, it, null) },
        records.newest?.let { Triple(Res.string.feature_overview_rec_newest, it, null) },
        records.mostTracks?.let { Triple(Res.string.feature_overview_rec_most_tracks, it, Res.string.feature_overview_rec_tracks) },
    )
    entries.forEach { (label, entry, format) ->
        val value = when (format) {
            Res.string.feature_overview_rec_minutes -> stringResource(format, minutes(entry.value))
            Res.string.feature_overview_rec_tracks -> stringResource(format, entry.value.toInt())
            else -> entry.value.toString()
        }
        RecordLine(stringResource(label), entry.record, value) { onRecordClick(entry.record.key) }
    }
    records.topArtist?.let { (artist, count) ->
        StatValueRow(stringResource(Res.string.feature_overview_rec_top_artist), artist.name, pluralStringResource(Res.plurals.feature_overview_records, count, count))
    }
    records.topDecade?.let { (decade, count) ->
        StatValueRow(
            stringResource(Res.string.feature_overview_rec_top_decade),
            stringResource(Res.string.feature_overview_rec_decade_value, decade),
            pluralStringResource(Res.plurals.feature_overview_records, count, count),
        )
    }
    MutedText(stringResource(Res.string.feature_overview_rec_note), Modifier.padding(top = 8.dp))
}

@Composable
internal fun CoverageCard(
    listened: Int,
    total: Int,
    daysToFinish: Int?,
    neverCount: Int,
    onShowNever: (Pair<String, Int>) -> Unit,
) {
    val percent = if (total == 0) 0 else listened * 100 / total
    StatValueRow(stringResource(Res.string.feature_overview_cov_listened), stringResource(Res.string.feature_overview_cov_listened_value, listened, total, percent), null, highlight = true)
    LinearProgressIndicator(progress = { if (total == 0) 0f else listened / total.toFloat() }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
    StatValueRow(
        stringResource(Res.string.feature_overview_cov_days),
        daysToFinish?.let { stringResource(Res.string.feature_overview_cov_days_value, it) } ?: "—",
        null,
    )
    if (daysToFinish == null) MutedText(stringResource(Res.string.feature_overview_cov_days_none))
    if (neverCount > 0) {
        val title = stringResource(Res.string.feature_overview_never_title)
        TextButton(onClick = { onShowNever(title to neverCount) }) {
            Text(stringResource(Res.string.feature_overview_cov_never_show, neverCount))
        }
    }
}

@Composable
internal fun RecordLine(overline: String?, record: RecordSummary, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RecordCover(record.cover, null, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)), thumbnail = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            overline?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
            Text(record.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                record.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OverviewSheetView(
    sheet: OverviewSheet,
    onDismiss: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onRecordClick: (String) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            sheet.title.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        MutedText(pluralStringResource(Res.plurals.feature_overview_records, sheet.records.size, sheet.records.size), Modifier.padding(horizontal = 24.dp))
        if (sheet.artistId > 0) {
            Row(Modifier.padding(horizontal = 12.dp)) {
                TextButton(onClick = { onArtistClick(sheet.artistId) }) {
                    Text(stringResource(Res.string.feature_overview_open_artist))
                }
                TextButton(onClick = { onSeparationClick(sheet.artistId) }) {
                    Text(stringResource(CoreUiRes.string.core_ui_credited_separation))
                }
            }
        }
        LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            items(sheet.records.sortedWith(compareBy({ it.artist.lowercase() }, { it.originalYear ?: it.year ?: 0 })), key = { it.key }) { record ->
                RecordLine(null, record, (record.originalYear ?: record.year)?.toString().orEmpty()) { onRecordClick(record.key) }
            }
        }
    }
}

/** Discogs value by decade: total or average per record, as columns; a tap lists the records of the decade. */
@Composable
internal fun DecadeValueBody(values: DecadeValues, onOpen: (Pair<String, List<RecordSummary>>) -> Unit) {
    var average by rememberSaveable { mutableStateOf(false) }
    val rows = values.rows.filter { it.withValue > 0 }
    SegmentedChoice(listOf(false to Res.string.feature_overview_value_total, true to Res.string.feature_overview_value_average), average) { average = it }
    Spacer(Modifier.height(16.dp))
    fun cents(row: DecadeValue) = if (average) row.averageCents else row.totalCents
    ColumnChart(
        columns = rows.map { row ->
            ChartColumn(
                "${row.decade}s",
                cents(row) / 100f,
                stringResource(
                    Res.string.feature_overview_value_detail, "${row.decade}s", formatEuro(cents(row).toInt()),
                    pluralStringResource(Res.plurals.feature_overview_records, row.withValue, row.withValue),
                ),
            )
        },
        color = MaterialTheme.colorScheme.primary,
        columnWidth = 52.dp,
        onColumnClick = { onOpen("${rows[it].decade}s" to rows[it].records) },
    )
    if (values.withoutValue > 0) {
        MutedText(
            pluralStringResource(Res.plurals.feature_overview_value_missing, values.withoutValue, values.withoutValue),
            Modifier.padding(top = 8.dp),
        )
    }
}
