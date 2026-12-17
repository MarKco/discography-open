package com.ilsecondodasinistra.discography.feature.overview

import org.jetbrains.compose.resources.StringResource
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_view_radar
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_view_pie
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_view_bars
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_unknown
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_title
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_sqrt_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_show_all
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_people_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_nationality_unknown
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_nationality_records_count
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_nationality_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_nationality_mixed
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_nationality_italian
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_nationality_foreign
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_multi_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_live_studio
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_live_partial
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_live_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_live_live
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_weight_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_weight_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_weight
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_tracks
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_top_decade
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_top_artist
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_shortest
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_records_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_records
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_oldest
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_no_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_newest
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_never
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_longest
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_labels
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_genres
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_finish_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_finish
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_estimated
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_duration_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_duration_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_duration
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_decade_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_countries
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_avg_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_average_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_average
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_artists
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_age_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_age_median
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_age
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_kpi_added_year
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_hours
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_growth_sheet
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_gender_unknown
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_gender_records_count
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_gender_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_gender_male
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_gender_female
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_empty
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_credited_players_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_credited_others_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_credited_empty
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_year_added
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_style
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_records
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_rarity
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_producer
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_pressing
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_nationality
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_live
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_label
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_growth
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_genre
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_gender
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_format
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_decade_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_decade
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_credited_players
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_credited_others
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_coverage
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_country
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_condition
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_artist_status
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_artist_hours
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_artist_formation
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_artist_country
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_card_age
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_artist_status_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_artist_hours_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_artist_formation_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_artist_country_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_age_note
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_age_before_count
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_summary
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import com.ilsecondodasinistra.discography.core.ui.TimelineCard
import com.ilsecondodasinistra.discography.core.ui.rememberTimelineChoice
import com.ilsecondodasinistra.discography.core.ui.TimelineCollectionChips
import com.ilsecondodasinistra.discography.core.ui.TimelineFull
import com.ilsecondodasinistra.discography.core.ui.TimelineKind
import com.ilsecondodasinistra.discography.core.ui.TimelineStyle
import androidx.compose.material3.FilterChip
import com.ilsecondodasinistra.discography.core.ui.SegmentedChoice
import com.ilsecondodasinistra.discography.core.ui.MutedText
import com.ilsecondodasinistra.discography.core.model.OverviewKpi
import com.ilsecondodasinistra.discography.core.model.OverviewKpis
import com.ilsecondodasinistra.discography.core.model.OverviewRecord
import com.ilsecondodasinistra.discography.core.model.formatEuro
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.StatTileGrid
import com.ilsecondodasinistra.discography.core.ui.TileData
import java.time.LocalDate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ilsecondodasinistra.discography.core.ui.NowPlayingLogo
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.component.LocalHazeState
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.OverviewDimension
import com.ilsecondodasinistra.discography.core.model.OverviewGroup
import com.ilsecondodasinistra.discography.core.model.OverviewStats
import com.ilsecondodasinistra.discography.core.ui.CollapsibleCard
import com.ilsecondodasinistra.discography.core.ui.CollapsibleSection
import com.ilsecondodasinistra.discography.core.ui.SkeletonRows
import com.ilsecondodasinistra.discography.core.ui.StatsPageSkeleton
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim
import com.ilsecondodasinistra.discography.core.ui.charts.ChartBar
import com.ilsecondodasinistra.discography.core.ui.charts.ChartColumn
import com.ilsecondodasinistra.discography.core.ui.charts.ColumnChart
import com.ilsecondodasinistra.discography.core.ui.charts.PieChart
import com.ilsecondodasinistra.discography.core.ui.charts.nationalityColor
import com.ilsecondodasinistra.discography.core.ui.charts.pieColors
import com.ilsecondodasinistra.discography.core.ui.charts.PieSlice
import com.ilsecondodasinistra.discography.core.ui.charts.HorizontalBars
import com.ilsecondodasinistra.discography.core.ui.charts.RadarAxis
import com.ilsecondodasinistra.discography.core.ui.charts.BarsSheet
import com.ilsecondodasinistra.discography.core.ui.charts.PeopleBars
import com.ilsecondodasinistra.discography.core.ui.charts.PeopleBarsSheet
import com.ilsecondodasinistra.discography.core.ui.charts.PersonBar
import com.ilsecondodasinistra.discography.core.ui.charts.RadarChart
import com.ilsecondodasinistra.discography.core.ui.ExcludeAuthorsChip
import com.ilsecondodasinistra.discography.core.ui.ExcludeMainChip
import com.ilsecondodasinistra.discography.core.ui.creditedAuthorsToggleId
import com.ilsecondodasinistra.discography.core.ui.creditedFilterOf
import com.ilsecondodasinistra.discography.core.ui.creditedMainToggleId
import com.ilsecondodasinistra.discography.core.ui.creditedRolesText
import com.ilsecondodasinistra.discography.core.model.CreditedKind
import com.ilsecondodasinistra.discography.core.model.RarityMode
import dev.chrisbanes.haze.hazeSource
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

internal val italian = Locale.ITALIAN
private const val TOP = 8

/** The charts, in page order: card id → what it slices by. */
private enum class ChartCard(val id: String, val dimension: OverviewDimension, val title: StringResource) {
    Genre("genre", OverviewDimension.Genre, Res.string.feature_overview_card_genre),
    Decade("decade", OverviewDimension.Decade, Res.string.feature_overview_card_decade),
    Age("age", OverviewDimension.AgeAtRelease, Res.string.feature_overview_card_age),
    Live("live", OverviewDimension.Live, Res.string.feature_overview_card_live),
    ArtistNationality("nationality", OverviewDimension.ArtistNationality, Res.string.feature_overview_card_nationality),
    ArtistCountry("artistCountry", OverviewDimension.ArtistCountry, Res.string.feature_overview_card_artist_country),
    ArtistStatus("artistStatus", OverviewDimension.ArtistStatus, Res.string.feature_overview_card_artist_status),
    ArtistFormation("artistFormation", OverviewDimension.ArtistFormation, Res.string.feature_overview_card_artist_formation),
    ArtistGender("gender", OverviewDimension.ArtistGender, Res.string.feature_overview_card_gender),
    Country("country", OverviewDimension.Country, Res.string.feature_overview_card_country),
    ArtistHours("artistHours", OverviewDimension.ArtistHours, Res.string.feature_overview_card_artist_hours),
    Producer("producer", OverviewDimension.Producer, Res.string.feature_overview_card_producer),
    Style("style", OverviewDimension.Style, Res.string.feature_overview_card_style),
    Format("format", OverviewDimension.Format, Res.string.feature_overview_card_format),
    Label("label", OverviewDimension.Label, Res.string.feature_overview_card_label),
    YearAdded("yearAdded", OverviewDimension.YearAdded, Res.string.feature_overview_card_year_added),
    Condition("condition", OverviewDimension.Condition, Res.string.feature_overview_card_condition),
    Pressing("pressing", OverviewDimension.Pressing, Res.string.feature_overview_card_pressing),
}

/** How a chart is drawn; saved in `radarCards`: the card id = radar, `<id>.pie` = pie, nothing = bars. */
internal enum class ChartView { Bars, Pie, Radar }

internal fun pieToggleId(cardId: String) = "$cardId.pie"

private fun chartViewOf(cardId: String, saved: Set<String>) = when {
    cardId in saved -> ChartView.Radar
    pieToggleId(cardId) in saved -> ChartView.Pie
    else -> ChartView.Bars
}

private const val RECORDS_ID = "records"
private const val COVERAGE_ID = "coverage"
private const val DECADE_VALUE_ID = "decadeValue"
private const val GROWTH_ID = "growth"
private const val RARITY_ID = "rarity"

@Composable
internal fun OverviewScreen(
    viewModel: OverviewViewModel,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onKpiSettings: () -> Unit,
    tabBarPadding: Dp,
    embedded: Boolean = false,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Embedded in the "Statistiche" page, whose tab row already covers the status bar and names the page.
    val top = if (embedded) 0.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val haze = LocalHazeState.current
    Box(Modifier.fillMaxSize().then(if (haze != null) Modifier.hazeSource(haze) else Modifier)) {
        LazyColumn(contentPadding = PaddingValues(top = top + 16.dp, bottom = tabBarPadding + 32.dp)) {
            if (!embedded) {
                item(key = "title") {
                    Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.feature_overview_title),
                            style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier.weight(1f),
                        )
                        NowPlayingLogo(onOpen = onRecordClick, hideWhenIdle = true)
                    }
                }
            }
            if (!state.loading && state.empty) {
                item(key = "empty") {
                    Text(
                        stringResource(Res.string.feature_overview_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
            if (state.loading) {
                item(key = "skeleton") { StatsPageSkeleton() }
            }
            if (state.loading || state.empty) return@LazyColumn

            item(key = "kpis") {
                CollapsibleSection("overview.kpis", stringResource(CoreUiRes.string.core_ui_summary), onKpiSettings) {
                    Kpis(state, LocalNowPlaying.current.overviewKpis.visible)
                }
            }

            item(key = "timeline") { OverviewTimeline(state, onRecordClick) }

            item(key = RECORDS_ID) {
                val records = state.records
                if (records != null) {
                    CollapsibleCard(
                        stringResource(Res.string.feature_overview_card_records),
                        RECORDS_ID in state.collapsed,
                        { viewModel.setCollapsed(RECORDS_ID, it) },
                    ) { RecordsCard(records, onRecordClick) }
                }
            }
            item(key = COVERAGE_ID) {
                val coverage = state.coverage
                val kpis = state.kpis
                if (coverage != null && kpis != null) {
                    CollapsibleCard(
                        stringResource(Res.string.feature_overview_card_coverage),
                        COVERAGE_ID in state.collapsed,
                        { viewModel.setCollapsed(COVERAGE_ID, it) },
                    ) {
                        CoverageCard(coverage.listened, kpis.records, coverage.daysToFinish, coverage.neverListened.size) {
                            viewModel.open(OverviewSheet(it.first, coverage.neverListened))
                        }
                    }
                }
            }
            ChartCard.entries.forEach { card ->
                if (card == ChartCard.Age) {
                    item(key = DECADE_VALUE_ID) {
                        val values = state.decadeValues
                        if (values != null && values.rows.any { it.withValue > 0 }) {
                            CollapsibleCard(
                                stringResource(Res.string.feature_overview_card_decade_value),
                                DECADE_VALUE_ID in state.collapsed,
                                { viewModel.setCollapsed(DECADE_VALUE_ID, it) },
                            ) {
                                DecadeValueBody(values) { viewModel.open(OverviewSheet(it.first, it.second)) }
                            }
                        }
                    }
                }
                item(key = card.id) {
                    val groups = state.groups[card.dimension].orEmpty()
                    if (groups.isNotEmpty()) {
                        CollapsibleCard(
                            stringResource(card.title),
                            card.id in state.collapsed,
                            { viewModel.setCollapsed(card.id, it) },
                        ) {
                            ChartBody(
                                card, groups, view = chartViewOf(card.id, state.radar), birthYear = state.birthYear,
                                onView = { viewModel.setView(card.id, it) },
                                onGroupClick = { group, label -> viewModel.open(OverviewSheet(label, group.records, group.artistId)) },
                            )
                        }
                    }
                }
                if (card == ChartCard.YearAdded) {
                    item(key = GROWTH_ID) {
                        val growth = state.growth
                        if (growth != null) {
                            CollapsibleCard(
                                stringResource(Res.string.feature_overview_card_growth),
                                GROWTH_ID in state.collapsed,
                                { viewModel.setCollapsed(GROWTH_ID, it) },
                            ) {
                                val sheetTitle = stringResource(Res.string.feature_overview_growth_sheet)
                                GrowthBody(growth) { year ->
                                    state.groups[OverviewDimension.YearAdded].orEmpty().firstOrNull { it.key == year }?.let {
                                        viewModel.open(OverviewSheet("$sheetTitle $year", it.records))
                                    }
                                }
                            }
                        }
                    }
                }
                if (card == ChartCard.Pressing) {
                    item(key = RARITY_ID) {
                        val collector = "$RARITY_ID.collector" in state.radar
                        val groups = state.rarity[if (collector) RarityMode.Collector else RarityMode.Casual].orEmpty()
                        if (groups.isNotEmpty()) {
                            CollapsibleCard(
                                stringResource(Res.string.feature_overview_card_rarity),
                                RARITY_ID in state.collapsed,
                                { viewModel.setCollapsed(RARITY_ID, it) },
                            ) {
                                RarityBody(
                                    groups, collector,
                                    onCollector = { viewModel.setRadar("$RARITY_ID.collector", it) },
                                    onGroupClick = { group, label -> viewModel.open(OverviewSheet(label, group.records)) },
                                )
                            }
                        }
                    }
                }
                if (card == ChartCard.Producer) {
                    CreditedKind.entries.forEach { kind ->
                        item(key = kind.cardId()) { CreditedCard(kind, state, viewModel, onArtistClick) }
                    }
                }
            }
        }
        if (!embedded) StatusBarScrim()
    }
    state.sheet?.let { sheet ->
        OverviewSheetView(
            sheet,
            onDismiss = viewModel::closeSheet,
            onArtistClick = {
                viewModel.closeSheet()
                onArtistClick(it)
            },
            onSeparationClick = {
                viewModel.closeSheet()
                onSeparationClick(it)
            },
        ) {
            viewModel.closeSheet()
            onRecordClick(it)
        }
    }
}

@Composable
private fun Kpis(state: OverviewUiState, tiles: List<OverviewKpi>) {
    val kpis = state.kpis ?: return
    StatTileGrid(tiles.map { it.tile(state, kpis) })
}

@Composable
private fun OverviewKpi.tile(state: OverviewUiState, kpis: OverviewKpis): TileData {
    val records = state.records
    val number = NumberFormat.getIntegerInstance(italian)
    @Composable fun label(id: StringResource) = stringResource(id)
    @Composable fun minutes(ms: Long?) = ms?.let { stringResource(Res.string.feature_overview_kpi_average_value, (it / 60_000).toInt()) } ?: "—"
    // A record that tops a ranking: its figure as value, its title as note.
    @Composable fun record(top: OverviewRecord?, value: @Composable (Long) -> String) = top?.let { value(it.value) to it.record.title } ?: ("—" to null)
    val (value, note) = when (this) {
        OverviewKpi.Records -> number.format(kpis.records) to null
        OverviewKpi.Artists -> number.format(kpis.artists) to null
        OverviewKpi.TotalMusic -> stringResource(Res.string.feature_overview_kpi_duration_value, number.format(kpis.totalMs / OverviewStats.HOUR_MS)) to
            stringResource(Res.string.feature_overview_kpi_duration_note, (kpis.totalMs / (24 * OverviewStats.HOUR_MS)).toInt())
        OverviewKpi.AverageDuration -> minutes(kpis.averageMs) to
            kpis.estimated.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.feature_overview_kpi_estimated, it, it) }
        OverviewKpi.Labels -> number.format(kpis.labels) to null
        OverviewKpi.Tracks -> number.format(kpis.tracks) to null
        OverviewKpi.AverageAge -> (kpis.averageAge?.let { stringResource(Res.string.feature_overview_kpi_age_value, number.format(it.roundToInt())) } ?: "—") to
            kpis.medianAge?.let { stringResource(Res.string.feature_overview_kpi_age_median, it) }
        OverviewKpi.Longest -> record(records?.longest) { minutes(it) }
        OverviewKpi.Shortest -> record(records?.shortest) { minutes(it) }
        OverviewKpi.Oldest -> record(records?.oldest) { "$it" }
        OverviewKpi.Newest -> record(records?.newest) { "$it" }
        OverviewKpi.NeverListened -> (state.coverage?.neverListened?.size?.let { number.format(it) } ?: "—") to null
        OverviewKpi.DaysToFinish -> (state.coverage?.daysToFinish?.let { number.format(it) } ?: "—") to
            stringResource(Res.string.feature_overview_kpi_finish_note)
        OverviewKpi.AverageValue -> {
            val rows = state.decadeValues?.rows.orEmpty()
            val valued = rows.sumOf { it.withValue }
            (if (valued == 0) "—" else formatEuro((rows.sumOf { it.totalCents } / valued).toInt())) to
                state.decadeValues?.withoutValue?.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.feature_overview_kpi_no_value, it, it) }
        }
        OverviewKpi.Genres -> number.format(state.groups[OverviewDimension.Genre].orEmpty().count { it.key.isNotEmpty() }) to null
        OverviewKpi.Countries -> number.format(state.groups[OverviewDimension.Country].orEmpty().count { it.key.isNotEmpty() }) to null
        OverviewKpi.TopDecade -> (records?.topDecade?.let { stringResource(Res.string.feature_overview_kpi_decade_value, it.first) } ?: "—") to
            records?.topDecade?.let { pluralStringResource(Res.plurals.feature_overview_kpi_records_note, it.second, it.second) }
        OverviewKpi.TopArtist -> (records?.topArtist?.first?.name ?: "—") to
            records?.topArtist?.let { pluralStringResource(Res.plurals.feature_overview_kpi_records_note, it.second, it.second) }
        OverviewKpi.Weight -> state.weight?.takeIf { it.copies > 0 }?.let { weight ->
            val kilos = NumberFormat.getNumberInstance(italian).apply { maximumFractionDigits = if (weight.kilos < 100) 1 else 0 }.format(weight.kilos)
            stringResource(Res.string.feature_overview_kpi_weight_value, kilos) to
                stringResource(Res.string.feature_overview_kpi_weight_note, weight.averageGrams)
        } ?: ("—" to null)
        OverviewKpi.AddedThisYear -> number.format(
            state.groups[OverviewDimension.YearAdded].orEmpty().firstOrNull { it.key == LocalDate.now().year.toString() }?.records?.size ?: 0,
        ) to null
    }
    return TileData(label(labelRes()), value, note)
}

private fun OverviewKpi.labelRes(): StringResource = when (this) {
    OverviewKpi.Records -> Res.string.feature_overview_kpi_records
    OverviewKpi.Artists -> Res.string.feature_overview_kpi_artists
    OverviewKpi.TotalMusic -> Res.string.feature_overview_kpi_duration
    OverviewKpi.AverageDuration -> Res.string.feature_overview_kpi_average
    OverviewKpi.Labels -> Res.string.feature_overview_kpi_labels
    OverviewKpi.Tracks -> Res.string.feature_overview_kpi_tracks
    OverviewKpi.AverageAge -> Res.string.feature_overview_kpi_age
    OverviewKpi.Longest -> Res.string.feature_overview_kpi_longest
    OverviewKpi.Shortest -> Res.string.feature_overview_kpi_shortest
    OverviewKpi.Oldest -> Res.string.feature_overview_kpi_oldest
    OverviewKpi.Newest -> Res.string.feature_overview_kpi_newest
    OverviewKpi.NeverListened -> Res.string.feature_overview_kpi_never
    OverviewKpi.DaysToFinish -> Res.string.feature_overview_kpi_finish
    OverviewKpi.AverageValue -> Res.string.feature_overview_kpi_avg_value
    OverviewKpi.Genres -> Res.string.feature_overview_kpi_genres
    OverviewKpi.Countries -> Res.string.feature_overview_kpi_countries
    OverviewKpi.TopDecade -> Res.string.feature_overview_kpi_top_decade
    OverviewKpi.TopArtist -> Res.string.feature_overview_kpi_top_artist
    OverviewKpi.AddedThisYear -> Res.string.feature_overview_kpi_added_year
    OverviewKpi.Weight -> Res.string.feature_overview_kpi_weight
}

@Composable
private fun ChartBody(
    card: ChartCard,
    groups: List<OverviewGroup>,
    view: ChartView,
    birthYear: Int,
    onView: (ChartView) -> Unit,
    onGroupClick: (OverviewGroup, String) -> Unit,
) {
    if (card.dimension == OverviewDimension.ArtistGender) {
        GenderPie(groups, onGroupClick)
        return
    }
    if (card.dimension == OverviewDimension.ArtistNationality) {
        NationalityPie(groups, onGroupClick)
        return
    }
    if (card.dimension == OverviewDimension.Live) {
        LivePie(groups, onGroupClick)
        return
    }
    val radar = view == ChartView.Radar
    val accent = MaterialTheme.colorScheme.primary
    val unknown = stringResource(Res.string.feature_overview_unknown)
    val hours = card.dimension == OverviewDimension.ArtistHours
    val age = card.dimension == OverviewDimension.AgeAtRelease
    val temporal = card.dimension == OverviewDimension.Decade || card.dimension == OverviewDimension.YearAdded ||
        card.dimension == OverviewDimension.ArtistFormation || age
    // A few huge categories (LPs) would flatten the rest: lengths follow the square root.
    val sqrt = card.dimension == OverviewDimension.Format
    // A long ranking of countries also reads as a pie or a radar once the tail is gathered in "Altri".
    val countries = card.dimension == OverviewDimension.ArtistCountry
    val compact = if (countries) OverviewStats.compact(groups) else emptyList()
    val labels = (groups + compact).associateWith { groupLabel(card.dimension, it.key, unknown) }
    @Composable fun valueText(group: OverviewGroup) =
        if (hours) stringResource(Res.string.feature_overview_hours, NumberFormat.getNumberInstance(italian).apply { maximumFractionDigits = 1 }.format(group.value))
        else NumberFormat.getIntegerInstance(italian).format(group.value.toInt())

    // Records out before you were born would flatten every other age column: they get a line of their own.
    val known = (if (countries) compact else groups).filter { it.key.isNotEmpty() && !(age && it.key == "-1") }
    // Only a handful of known categories makes a readable radar; the toggle is hidden otherwise.
    val radarCapable = if (countries) known.size >= OverviewStats.RADAR_MIN else OverviewStats.radarCapable(known.size)
    if (countries && radarCapable) {
        SegmentedChoice(
            listOf(
                ChartView.Bars to Res.string.feature_overview_view_bars,
                ChartView.Pie to Res.string.feature_overview_view_pie,
                ChartView.Radar to Res.string.feature_overview_view_radar,
            ),
            view,
            onView,
        )
        Spacer(Modifier.height(16.dp))
    } else if (radarCapable) {
        SegmentedChoice(
            listOf(false to Res.string.feature_overview_view_bars, true to Res.string.feature_overview_view_radar),
            radar,
        ) { onView(if (it) ChartView.Radar else ChartView.Bars) }
        Spacer(Modifier.height(16.dp))
    }
    when {
        countries && radarCapable && view == ChartView.Pie -> CountryPie(compact, labels, onGroupClick)
        radar && radarCapable -> {
            // Chronological and quality orders mean something; the others read better alphabetically.
            val axes = if (temporal || countries || card.dimension == OverviewDimension.Condition || card.dimension == OverviewDimension.Format) known
            else known.sortedBy { labels.getValue(it).lowercase(italian) }
            RadarChart(axes.map { RadarAxis("${labels.getValue(it)}\n${valueText(it)}", it.value) }, accent, sqrtScale = sqrt)
        }
        temporal -> ColumnChart(
            columns = known.map {
                // Ages are columns "0 … N": the full wording only shows when one is tapped.
                ChartColumn(if (age) it.key else labels.getValue(it), it.value, "${labels.getValue(it)}: ${valueText(it)}")
            },
            color = accent,
            columnWidth = if (card.dimension == OverviewDimension.Decade || card.dimension == OverviewDimension.ArtistFormation) 44.dp else if (age) 28.dp else 36.dp,
            startAtEnd = !age,
            onColumnClick = { onGroupClick(known[it], labels.getValue(known[it])) },
        )
        else -> {
            var listOpen by rememberSaveable(card.id) { mutableStateOf(false) }
            val shown = groups.take(TOP)
            HorizontalBars(
                bars = shown.map { ChartBar(labels.getValue(it), it.value, valueText(it)) },
                color = accent,
                onBarClick = { onGroupClick(shown[it], labels.getValue(shown[it])) },
                sqrtScale = sqrt,
            )
            if (groups.size > TOP) {
                TextButton(onClick = { listOpen = true }) { Text(stringResource(Res.string.feature_overview_show_all, groups.size)) }
            }
            // The whole ranking in a lazy sheet: hundreds of bars in the card itself froze the page.
            if (listOpen) {
                BarsSheet(
                    title = stringResource(card.title),
                    items = groups,
                    maxValue = groups.maxOf { it.value },
                    color = accent,
                    onDismiss = { listOpen = false },
                    sqrtScale = sqrt,
                    onItemClick = { onGroupClick(it, labels.getValue(it)) },
                ) { ChartBar(labels.getValue(it), it.value, valueText(it)) }
            }
        }
    }
    val note = when (card.dimension) {
        OverviewDimension.Genre, OverviewDimension.Style, OverviewDimension.Label -> Res.string.feature_overview_multi_note
        OverviewDimension.ArtistHours -> Res.string.feature_overview_artist_hours_note
        OverviewDimension.Producer -> Res.string.feature_overview_people_note
        OverviewDimension.ArtistCountry -> Res.string.feature_overview_artist_country_note
        OverviewDimension.ArtistStatus -> Res.string.feature_overview_artist_status_note
        OverviewDimension.ArtistFormation -> Res.string.feature_overview_artist_formation_note
        OverviewDimension.Format -> Res.string.feature_overview_sqrt_note
        else -> null
    }
    note?.let { MutedText(stringResource(it), Modifier.padding(top = 8.dp)) }
    if (age) {
        groups.firstOrNull { it.key == "-1" }?.let { before ->
            TextButton(onClick = { onGroupClick(before, labels.getValue(before)) }) {
                Text(stringResource(Res.string.feature_overview_age_before_count, before.value.toInt()))
            }
        }
        MutedText(stringResource(Res.string.feature_overview_age_note, birthYear), Modifier.padding(top = 8.dp))
    }
    // The "-1" group of the age chart is not "unknown": without any record lacking a year there is no empty-key group at all.
    if (temporal) {
        groups.firstOrNull { it.key.isEmpty() }?.let { missing ->
            MutedText("$unknown: ${valueText(missing)}", Modifier.padding(top = 8.dp))
        }
    }
}

private fun CreditedKind.cardId() = when (this) {
    CreditedKind.Players -> "creditedPlayers"
    CreditedKind.Others -> "creditedOthers"
}

/**
 * Credited people ranked by the copies they are credited on: those who played or produced, or everyone else (design, photos,
 * mastering…). A tap on a name opens the artist's page (when Discogs knows them), a tap on the rest of the row lists the records.
 */
@Composable
private fun CreditedCard(kind: CreditedKind, state: OverviewUiState, viewModel: OverviewViewModel, onArtistClick: (Long) -> Unit) {
    val credited = state.credited
    if (credited != null && credited.values.all { it.isEmpty() }) return
    val id = kind.cardId()
    val filter = creditedFilterOf(id, kind, state.radar)
    val groups = credited?.get(filter).orEmpty()
    val players = kind == CreditedKind.Players
    CollapsibleCard(
        stringResource(if (players) Res.string.feature_overview_card_credited_players else Res.string.feature_overview_card_credited_others),
        id in state.collapsed,
        { viewModel.setCollapsed(id, it) },
    ) {
        // Shared with Ascolti and computed apart: it may come after the rest of the page.
        if (credited == null) {
            SkeletonRows()
            return@CollapsibleCard
        }
        if (players) {
            ExcludeMainChip(exclude = !filter.includeMain, onChange = { viewModel.setRadar(creditedMainToggleId(id), !it) })
        } else {
            ExcludeAuthorsChip(exclude = filter.excludeAuthors, onChange = { viewModel.setRadar(creditedAuthorsToggleId(id), it) })
        }
        Spacer(Modifier.height(12.dp))
        if (groups.isEmpty()) {
            MutedText(stringResource(Res.string.feature_overview_credited_empty))
            return@CollapsibleCard
        }
        var listOpen by rememberSaveable { mutableStateOf(false) }
        val shown = groups.take(TOP)
        val number = NumberFormat.getIntegerInstance(italian)
        PeopleBars(
            bars = shown.map { PersonBar(it.key, creditedRolesText(it.roles), it.value, number.format(it.value.toInt()), it.artistId > 0) },
            color = MaterialTheme.colorScheme.primary,
            onNameClick = { onArtistClick(shown[it].artistId) },
            onBarClick = { viewModel.open(OverviewSheet(shown[it].key, shown[it].records, shown[it].artistId)) },
        )
        if (groups.size > TOP) {
            TextButton(onClick = { listOpen = true }) { Text(stringResource(Res.string.feature_overview_show_all, groups.size)) }
        }
        // Thousands of people: a lazy sheet builds only the rows on screen (a column of 5000 froze the app).
        if (listOpen) {
            PeopleBarsSheet(
                title = stringResource(if (players) Res.string.feature_overview_card_credited_players else Res.string.feature_overview_card_credited_others),
                items = groups,
                maxValue = groups.maxOf { it.value },
                color = MaterialTheme.colorScheme.primary,
                onDismiss = { listOpen = false },
                // Leaving for a page: the sheet closes first.
                onNameClick = { listOpen = false; onArtistClick(it.artistId) },
                onItemClick = { viewModel.open(OverviewSheet(it.key, it.records, it.artistId)) },
            ) { PersonBar(it.key, creditedRolesText(it.roles), it.value, number.format(it.value.toInt()), it.artistId > 0) }
        }
        MutedText(
            stringResource(if (players) Res.string.feature_overview_credited_players_note else Res.string.feature_overview_credited_others_note),
            Modifier.padding(top = 8.dp),
        )
    }
}

/** Records by the nationality of their artists: Italians, foreigners, mixed bills and what can't be decided; empty slices are left out. */
@Composable
private fun NationalityPie(groups: List<OverviewGroup>, onGroupClick: (OverviewGroup, String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val number = NumberFormat.getIntegerInstance(italian)
    val rows = OverviewStats.NATIONALITY_KEYS.mapNotNull { key -> groups.firstOrNull { it.key == key && it.value > 0 } }
    val slices = rows.map { group ->
        val (nationality, label) = when (group.key) {
            "Italian" -> Nationality.Italian to stringResource(Res.string.feature_overview_nationality_italian)
            "Foreign" -> Nationality.Foreign to stringResource(Res.string.feature_overview_nationality_foreign)
            "Mixed" -> Nationality.Mixed to stringResource(Res.string.feature_overview_nationality_mixed)
            else -> Nationality.Unknown to stringResource(Res.string.feature_overview_nationality_unknown)
        }
        val count = pluralStringResource(Res.plurals.feature_overview_nationality_records_count, group.value.toInt(), group.value.toInt())
        PieSlice(label = label, value = group.value, color = nationalityColor(nationality, scheme), detail = "$label: $count", valueText = count)
    }
    PieChart(
        slices = slices,
        centerText = number.format(rows.sumOf { it.value.toInt() }),
        onSliceClick = { index -> onGroupClick(rows[index], slices[index].label) },
    )
    MutedText(stringResource(Res.string.feature_overview_nationality_note), Modifier.padding(top = 8.dp))
}

/** Records by live / partly live / studio, as a donut; empty slices are left out. */
@Composable
private fun LivePie(groups: List<OverviewGroup>, onGroupClick: (OverviewGroup, String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val number = NumberFormat.getIntegerInstance(italian)
    val rows = OverviewStats.LIVE_KEYS.mapNotNull { key -> groups.firstOrNull { it.key == key && it.value > 0 } }
    val slices = rows.map { group ->
        val (label, color) = when (group.key) {
            "Live" -> stringResource(Res.string.feature_overview_live_live) to scheme.tertiary
            "Partial" -> stringResource(Res.string.feature_overview_live_partial) to scheme.secondary
            else -> stringResource(Res.string.feature_overview_live_studio) to scheme.outlineVariant
        }
        val count = pluralStringResource(Res.plurals.feature_overview_nationality_records_count, group.value.toInt(), group.value.toInt())
        PieSlice(label = label, value = group.value, color = color, detail = "$label: $count", valueText = count)
    }
    PieChart(
        slices = slices,
        centerText = number.format(rows.sumOf { it.value.toInt() }),
        onSliceClick = { index -> onGroupClick(rows[index], slices[index].label) },
    )
    MutedText(stringResource(Res.string.feature_overview_live_note), Modifier.padding(top = 8.dp))
}

/** The first countries of a ranking, "Altri" and the unknown ones as a donut. */
@Composable
private fun CountryPie(groups: List<OverviewGroup>, labels: Map<OverviewGroup, String>, onGroupClick: (OverviewGroup, String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val number = NumberFormat.getIntegerInstance(italian)
    val colors = pieColors(scheme.primary, groups.count { it.key.isNotEmpty() && it.key != OverviewStats.OTHERS_KEY })
    var next = 0
    val slices = groups.map { group ->
        val label = labels.getValue(group)
        val count = pluralStringResource(Res.plurals.feature_overview_nationality_records_count, group.value.toInt(), group.value.toInt())
        val color = when (group.key) {
            "" -> scheme.outlineVariant
            OverviewStats.OTHERS_KEY -> scheme.outline
            else -> colors[next++]
        }
        PieSlice(label = label, value = group.value, color = color, detail = "$label: $count", valueText = count)
    }
    PieChart(
        slices = slices,
        centerText = number.format(groups.sumOf { it.value.toInt() }),
        onSliceClick = { index -> onGroupClick(groups[index], slices[index].label) },
    )
}

/** Records by the gender of their artists: men, women and what can't be decided (a band is female with at least half women). */
@Composable
private fun GenderPie(groups: List<OverviewGroup>, onGroupClick: (OverviewGroup, String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val number = NumberFormat.getIntegerInstance(italian)
    val rows = OverviewStats.GENDER_KEYS.mapNotNull { key -> groups.firstOrNull { it.key == key } }
    val slices = rows.map { group ->
        val label = stringResource(
            when (group.key) {
                "Male" -> Res.string.feature_overview_gender_male
                "Female" -> Res.string.feature_overview_gender_female
                else -> Res.string.feature_overview_gender_unknown
            },
        )
        val count = pluralStringResource(Res.plurals.feature_overview_gender_records_count, group.value.toInt(), group.value.toInt())
        PieSlice(
            label = label,
            value = group.value,
            color = when (group.key) {
                "Male" -> scheme.primary
                "Female" -> scheme.tertiary
                else -> scheme.outlineVariant
            },
            detail = "$label: $count",
            valueText = count,
        )
    }
    PieChart(
        slices = slices,
        centerText = number.format(rows.sumOf { it.value.toInt() }),
        onSliceClick = { index -> onGroupClick(rows[index], slices[index].label) },
    )
    MutedText(stringResource(Res.string.feature_overview_gender_note), Modifier.padding(top = 8.dp))
}


/** "Cronologia": the records on the day they joined the collection, or on their first release. */
@Composable
private fun OverviewTimeline(state: OverviewUiState, onRecordClick: (String) -> Unit) {
    val (released, setReleased) = rememberTimelineChoice("timeline", listOf(false, true)) { if (it) "released" else "added" }
    TimelineCard(
        id = "timeline",
        style = if (released) TimelineStyle.Released else TimelineStyle.Added,
        events = if (released) state.timelineReleased else state.timelineAdded,
        onRecordClick = onRecordClick,
        full = TimelineFull(TimelineKind.Collection),
        controls = { TimelineCollectionChips(released, setReleased) },
    )
}
