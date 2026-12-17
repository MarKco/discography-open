package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_countries_unknown
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_countries_radar
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_countries_pie
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_countries_others
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_countries_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_countries
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_compare_records_count
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_by_records
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_by_listens
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.CountrySlice
import com.ilsecondodasinistra.discography.core.model.OverviewStats
import com.ilsecondodasinistra.discography.core.model.RecordStat
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.SegmentedChoice
import com.ilsecondodasinistra.discography.core.ui.charts.PieChart
import com.ilsecondodasinistra.discography.core.ui.charts.PieSlice
import com.ilsecondodasinistra.discography.core.ui.charts.RadarAxis
import com.ilsecondodasinistra.discography.core.ui.charts.RadarChart
import com.ilsecondodasinistra.discography.core.ui.charts.pieColors
import com.ilsecondodasinistra.discography.core.ui.formatListenWeight
import com.ilsecondodasinistra.discography.core.ui.isoCountryLabel
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import java.text.NumberFormat
import java.util.Locale

private const val ID = "countries"

/**
 * The records listened to in the period by the country of their artists (the first seven, "Altri" and the unknown ones), as a
 * donut or a radar (the choice is remembered like the other radar charts), counted one each or by their listens.
 */
@Composable
internal fun CountriesCard(records: List<CountrySlice>, listens: List<CountrySlice>, open: (String, List<RecordStat>) -> Unit) {
    if (records.isEmpty()) return
    val ui = LocalNowPlaying.current
    var byListens by rememberSaveable { mutableStateOf(false) }
    val shown = if (byListens) listens else records
    val known = shown.filter { it.key.isNotEmpty() }
    val radarCapable = known.size >= OverviewStats.RADAR_MIN
    val radar = radarCapable && "stats.$ID" in ui.radarCards
    val scheme = MaterialTheme.colorScheme
    val number = NumberFormat.getIntegerInstance(Locale.ITALIAN)
    Card(ID, stringResource(Res.string.feature_listeningstats_countries), defaultCollapsed = false) {
        SegmentedChoice(
            listOf(false to Res.string.feature_listeningstats_by_records, true to Res.string.feature_listeningstats_by_listens),
            byListens,
        ) { byListens = it }
        if (radarCapable) {
            Spacer(Modifier.height(8.dp))
            SegmentedChoice(
                listOf(false to Res.string.feature_listeningstats_countries_pie, true to Res.string.feature_listeningstats_countries_radar),
                radar,
            ) { ui.actions.setCardRadar("stats.$ID", it) }
        }
        Spacer(Modifier.height(16.dp))
        @Composable fun label(slice: CountrySlice) = when (slice.key) {
            "" -> stringResource(Res.string.feature_listeningstats_countries_unknown)
            OverviewStats.OTHERS_KEY -> stringResource(Res.string.feature_listeningstats_countries_others)
            else -> isoCountryLabel(slice.key)
        }
        @Composable fun text(value: Float) =
            if (byListens) listenCountText(value)
            else pluralStringResource(Res.plurals.feature_listeningstats_compare_records_count, value.toInt(), value.toInt())
        val labels = shown.map { label(it) }
        if (radar) {
            RadarChart(
                shown.indices.filter { shown[it].key.isNotEmpty() }.map { RadarAxis("${labels[it]}\n${text(shown[it].value)}", shown[it].value) },
                scheme.primary,
            )
        } else {
            val colors = pieColors(scheme.primary, known.count { it.key != OverviewStats.OTHERS_KEY })
            var next = 0
            val slices = shown.mapIndexed { index, slice ->
                val color = when (slice.key) {
                    "" -> scheme.outlineVariant
                    OverviewStats.OTHERS_KEY -> scheme.outline
                    else -> colors[next++]
                }
                PieSlice(labels[index], slice.value, color, "${labels[index]}: ${text(slice.value)}", text(slice.value))
            }
            PieChart(
                slices = slices,
                centerText = if (byListens) formatListenWeight(shown.sumOf { it.value.toDouble() }.toFloat()) else number.format(shown.sumOf { it.value.toInt() }),
                onSliceClick = { index -> open(slices[index].label, shown[index].records) },
            )
        }
        Text(
            stringResource(Res.string.feature_listeningstats_countries_note),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
