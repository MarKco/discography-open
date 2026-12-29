package com.ilsecondodasinistra.discography.feature.listeningstats

import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_week_of
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_title
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_others
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_open
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_hint
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_top_records
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_top_artists
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_title
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_show_all
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_period_all
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_period_30
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_period_12
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_percent_small
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_percent
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_multi_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_measure_listens
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_measure_hours
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_least_listened
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_week
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_top_record
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_top_decade
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_top_artist
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_today
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_streak
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_share_small
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_share
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_records
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_pace_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_pace
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_never
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_listens_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_listens
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_hours
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_decade_value
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_best_streak
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_kpi_best
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_group_year
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_group_week
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_group_month
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_group_label
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_group_genre
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_group_format
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_group_folder
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_group_decade
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_group_artist
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_format_ten
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_format_single_lp
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_format_seven
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_format_other
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_format_multi_lp
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_format_double_lp
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_format_box
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_empty
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_detail
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_decades_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_decades_listens
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_decades_collection
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_decades_both
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_decades
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_decade_2000
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_decade
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_days
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_calendar
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_back
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_summary
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credited_separation
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credited_open_artist
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import com.ilsecondodasinistra.discography.core.model.ListeningKpi
import com.ilsecondodasinistra.discography.core.model.StatsKpis
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.StatTileGrid
import com.ilsecondodasinistra.discography.core.ui.StatsPageSkeleton
import com.ilsecondodasinistra.discography.core.ui.TileData
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.ilsecondodasinistra.discography.core.model.Trend
import com.ilsecondodasinistra.discography.core.model.TimelineSources
import com.ilsecondodasinistra.discography.core.ui.TimelineCard
import com.ilsecondodasinistra.discography.core.ui.TimelineFull
import com.ilsecondodasinistra.discography.core.ui.TimelineKind
import com.ilsecondodasinistra.discography.core.ui.TimelineStyle
import androidx.compose.runtime.remember
import com.ilsecondodasinistra.discography.core.ui.charts.StackedAreaChart
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.ilsecondodasinistra.discography.core.ui.StreamingIncludedMark
import com.ilsecondodasinistra.discography.core.model.StreamingCards
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ilsecondodasinistra.discography.core.ui.NowPlayingLogo
import com.ilsecondodasinistra.discography.core.model.StorySpan
import androidx.compose.material.icons.rounded.AutoStories
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_choose
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.component.LocalHazeState
import dev.chrisbanes.haze.hazeSource
import com.ilsecondodasinistra.discography.core.model.CreditedKind
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.HistoryPeriod
import com.ilsecondodasinistra.discography.core.model.DecadeShare
import com.ilsecondodasinistra.discography.core.model.RecordStat
import com.ilsecondodasinistra.discography.core.model.StatsGroup
import com.ilsecondodasinistra.discography.core.model.StatsGrouping
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.StatsPeriod
import com.ilsecondodasinistra.discography.core.ui.CollapsibleCard
import com.ilsecondodasinistra.discography.core.ui.CollapsibleSection
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.charts.BarsSheet
import com.ilsecondodasinistra.discography.core.ui.charts.CalendarHeatmap
import com.ilsecondodasinistra.discography.core.ui.charts.ChartBar
import com.ilsecondodasinistra.discography.core.ui.charts.ChartColumn
import com.ilsecondodasinistra.discography.core.ui.charts.ColumnChart
import com.ilsecondodasinistra.discography.core.ui.charts.HorizontalBars
import com.ilsecondodasinistra.discography.core.ui.charts.LegendDot
import com.ilsecondodasinistra.discography.core.ui.charts.PairedBar
import com.ilsecondodasinistra.discography.core.ui.charts.PairedBars
import com.ilsecondodasinistra.discography.core.ui.formatHours
import com.ilsecondodasinistra.discography.core.ui.formatListenWeight
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val italian = Locale.ITALIAN
private val monthShort = DateTimeFormatter.ofPattern("MMM", italian)
private val monthYear = DateTimeFormatter.ofPattern("MMM yyyy", italian)
private val dayMonth = DateTimeFormatter.ofPattern("d MMM yyyy", italian)
private val dayFull = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", italian)

@Composable
internal fun ListeningStatsScreen(
    viewModel: ListeningStatsViewModel,
    /** Null when the page is a tab of the home: no back arrow, and room for the tab bar. */
    onBack: (() -> Unit)?,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onKpiSettings: () -> Unit,
    onHistoryClick: (HistoryPeriod) -> Unit,
    onTrendClick: () -> Unit,
    onVinylStoryClick: (StorySpan) -> Unit,
    tabBarPadding: Dp = 0.dp,
    embedded: Boolean = false,
) {
    var choosingStory by rememberSaveable { mutableStateOf(false) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val top = if (embedded) 0.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = if (onBack == null) tabBarPadding else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val accent = MaterialTheme.colorScheme.primary
    // As a home tab, the content blurs under the frosted tab bar like the other tabs.
    val haze = LocalHazeState.current
    val marks = StreamingMarks(shown = state.lastfm.available, globalOn = state.lastfm.enabled, diff = state.streamDiff)
    CompositionLocalProvider(LocalStreamingMarks provides marks) {
        val toggleStreaming = rememberStreamingToggle()
        Box(Modifier.fillMaxSize().then(if (haze != null && onBack == null) Modifier.hazeSource(haze) else Modifier)) {
            LazyColumn(contentPadding = PaddingValues(top = top + if (onBack != null) 64.dp else 16.dp, bottom = bottom + 32.dp)) {
                item(key = "title") {
                    Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.feature_listeningstats_title),
                            style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.vinylDays.isNotEmpty()) IconButton(onClick = { choosingStory = true }) {
                            Icon(Icons.Rounded.AutoStories, stringResource(Res.string.feature_listeningstats_story_choose))
                        }
                        if (state.lastfm.available) LastfmToggleButton(state.lastfm, viewModel::setLastfm)
                        if (onBack == null) NowPlayingLogo(onOpen = onRecordClick, hideWhenIdle = true)
                    }
                }
                // The Last.fm history is asked for here, wherever the user came from (the sync brings the name, the download is the user's to start).
                item(key = "lastfmDownload") { LastfmDownloadCard(state.lastfm, viewModel::downloadLastfm) }
                if (!state.loading && state.empty) {
                    item(key = "empty") {
                        Text(
                            stringResource(Res.string.feature_listeningstats_empty),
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
                item(key = "period") {
                    PeriodSelector(state.period, viewModel::setPeriod)
                }
                item(key = "kpis") {
                    val s = state.of("kpis")
                    if (s.kpis != null) {
                        CollapsibleSection("stats.kpis", stringResource(CoreUiRes.string.core_ui_summary), onKpiSettings, streaming = marks.shown,
                            streamingOff = !marks.isOn("kpis"), onStreamingToggle = { toggleStreaming("kpis") },
                        ) {
                            Kpis(s, LocalNowPlaying.current.listeningKpis.visible, onHistoryClick)
                        }
                    }
                }
                item(key = "timeline") {
                    val s = state.of("timeline")
                    ListeningTimeline(s, onRecordClick)
                }
                item(key = "streamVersus") { state.streamVersus?.let { StreamVersusCard(it, accent) } }
                item(key = "recent") {
                    val s = state.of("recent")
                    RecentListensCard(s.recent, s.today, onShowAll = { onHistoryClick(HistoryPeriod.All) }, onRecordClick = onRecordClick)
                }
                item(key = "trend") {
                    val s = state.of("trend")
                    Card("trend", stringResource(Res.string.feature_listeningstats_trend)) {
                        MeasureSelector(s.measure, viewModel::setMeasure)
                        Spacer(Modifier.height(10.dp))
                        GroupingSelector(s.grouping, viewModel::setGrouping)
                        Spacer(Modifier.height(16.dp))
                        val title = @Composable { group: StatsGroup -> groupTitle(s.grouping, group) }
                        if (s.grouping.temporal) {
                            val columns = s.groups.mapIndexed { index, group ->
                                ChartColumn(
                                    label = columnLabel(s.grouping, group.key),
                                    value = group.value,
                                    detail = stringResource(Res.string.feature_listeningstats_detail, title(group), valueText(s.measure, group.value)),
                                    marker = columnMarker(s.grouping, s.groups, index),
                                )
                            }
                            val titles = s.groups.map { title(it) }
                            ColumnChart(
                                columns = columns,
                                color = accent,
                                onColumnClick = { index ->
                                    s.groups[index].takeIf { it.value > 0f }?.let { viewModel.openGroup(titles[index], it, alt = s !== state) }
                                },
                            )
                        } else {
                            var listOpen by rememberSaveable(s.grouping) { mutableStateOf(false) }
                            val shown = s.groups.take(10)
                            val titles = shown.map { title(it) }
                            HorizontalBars(
                                bars = shown.mapIndexed { i, g -> ChartBar(titles[i], g.value, valueText(s.measure, g.value)) },
                                color = accent,
                                onBarClick = { viewModel.openGroup(titles[it], shown[it], alt = s !== state) },
                            )
                            if (s.groups.size > 10) {
                                TextButton(onClick = { listOpen = true }) {
                                    Text(stringResource(Res.string.feature_listeningstats_show_all, s.groups.size))
                                }
                            }
                            // The whole ranking in a lazy sheet: only the rows on screen are built.
                            if (listOpen) {
                                val allTitles = s.groups.map { title(it) }
                                BarsSheet(
                                    title = stringResource(Res.string.feature_listeningstats_trend),
                                    items = s.groups.indices.toList(),
                                    maxValue = s.groups.maxOf { it.value },
                                    color = accent,
                                    onDismiss = { listOpen = false },
                                    onItemClick = { viewModel.openGroup(allTitles[it], s.groups[it], alt = s !== state) },
                                ) { ChartBar(allTitles[it], s.groups[it].value, valueText(s.measure, s.groups[it].value)) }
                            }
                            if (s.grouping == StatsGrouping.Genre || s.grouping == StatsGrouping.Artist) {
                                Text(
                                    stringResource(Res.string.feature_listeningstats_multi_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }
                }
                item(key = "trendOverTime") {
                    val s = state.of("trendOverTime")
                    TrendCard(s.trend, onTrendClick)
                }
                item(key = "calendar") {
                    val s = state.of("calendar")
                    Card("calendar", stringResource(Res.string.feature_listeningstats_calendar)) {
                        CalendarHeatmap(
                            daily = s.daily,
                            today = s.today,
                            color = accent,
                            onDayClick = { day ->
                                viewModel.openDay(day.format(dayFull).replaceFirstChar { it.uppercase() }, day, alt = s !== state)
                            },
                        )
                    }
                }
                item(key = "timing") {
                    val s = state.of("timing")
                    s.timing?.let { TimingCard(it, s.period) { title, day, hours -> viewModel.openTiming(title, day, hours, alt = s !== state) } }
                }
                item(key = "decades") {
                    val s = state.of("decades")
                    if (s.decades.isNotEmpty()) DecadesCard(s.decades)
                }
                item(key = "gender") {
                    val s = state.of("gender")
                    GenderCard(s.genderCollection, s.genderRecords, s.genderListens, viewModel::openRecords)
                }
                item(key = "nationality") {
                    val s = state.of("nationality")
                    NationalityCard(s.nationalityCollection, s.nationalityRecords, s.nationalityListens, viewModel::openRecords)
                }
                item(key = "live") {
                    val s = state.of("live")
                    LiveCard(s.liveCollection, s.liveRecords, s.liveListens, viewModel::openRecords)
                }
                item(key = "countries") {
                    val s = state.of("countries")
                    CountriesCard(s.countryRecords, s.countryListens, viewModel::openRecords)
                }
                item(key = "topRecords") {
                    val s = state.of("topRecords")
                    Card("topRecords", stringResource(Res.string.feature_listeningstats_top_records)) {
                        s.topRecords.forEachIndexed { index, stat ->
                            RecordRow(index + 1, stat, valueText(s.measure, stat.value(s.measure))) { onRecordClick(stat.record.key) }
                        }
                    }
                }
                item(key = "topArtists") {
                    val s = state.of("topArtists")
                    Card("topArtists", stringResource(Res.string.feature_listeningstats_top_artists)) {
                        HorizontalBars(
                            bars = s.topArtists.map {
                                val value = if (s.measure == StatsMeasure.Listens) it.listens else it.hours
                                ChartBar(it.artist.name, value, valueText(s.measure, value))
                            },
                            color = accent,
                            onBarClick = { index -> s.topArtists[index].artist.id.takeIf { it != 0L }?.let(onArtistClick) },
                        )
                    }
                }
                item(key = "streamOnly") { StreamOnlyCard(state.streamOnly, state.measure, onRecordClick) }
                item(key = "creditedPlayers") {
                    val s = state.of("creditedPlayers")
                    CreditedCard(CreditedKind.Players, s.credited, s.measure, viewModel::openCredited, onArtistClick)
                }
                item(key = "creditedOthers") {
                    val s = state.of("creditedOthers")
                    CreditedCard(CreditedKind.Others, s.credited, s.measure, viewModel::openCredited, onArtistClick)
                }
                item(key = "leastListened") {
                    val s = state.of("leastListened")
                    if (s.leastListened.isNotEmpty()) {
                        Card("leastListened", stringResource(Res.string.feature_listeningstats_least_listened)) {
                            s.leastListened.forEachIndexed { index, stat ->
                                RecordRow(index + 1, stat, listenCountText(stat.listens)) { onRecordClick(stat.record.key) }
                            }
                        }
                    }
                }
                item(key = "streamedFirst") { StreamedFirstCard(state.streamedFirst, onRecordClick) }
                item(key = "forgotten") {
                    val s = state.of("forgotten")
                    ForgottenCard(s.forgotten, s.forgottenTotal, s.today, viewModel::moreForgotten, onRecordClick)
                }
                item(key = "year") {
                    val s = state.of("year")
                    s.year?.let { YearCard(it, viewModel::setYear, onRecordClick, onVinylStoryClick, onOtherSpan = { choosingStory = true }) }
                }
                item(key = "curiosities") {
                    val s = state.of("curiosities")
                    CuriositiesCard(s.curiosities, s.today, onRecordClick, onArtistClick)
                }
                item(key = "anniversaries") {
                    state.anniversaries?.let { AnniversariesCard(it, onRecordClick) }
                }
            }
            if (!embedded) StatusBarScrim()
            if (onBack != null) {
                FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_listeningstats_back))
                }
            }
        }
    }
    if (choosingStory) StorySpanSheet(
        state.vinylDays, state.today,
        onPick = {
            choosingStory = false
            onVinylStoryClick(it)
        },
        onDismiss = { choosingStory = false },
    )
    state.sheet?.let { sheet ->
        RecordsSheet(
            sheet, state.measure, onDismiss = viewModel::closeSheet,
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

internal fun RecordStat.value(measure: StatsMeasure) = if (measure == StatsMeasure.Listens) listens else hours

@Composable
internal fun valueText(measure: StatsMeasure, value: Float): String =
    if (measure == StatsMeasure.Listens) listenCountText(value) else formatHours(value)

/**
 * Where the page stands about Last.fm: [shown] = a user is set, so every card wears the mark (red = it counts the streaming, grey = it does not); [globalOn] = the switch of
 * the page; [diff] = the cards (ids without `stats.`) that differ from the switch. A tap on a card's mark flips that card only.
 */
internal class StreamingMarks(val shown: Boolean = false, val globalOn: Boolean = false, val diff: Set<String> = emptySet()) {
    fun isOn(card: String) = globalOn != (card in diff)
}

internal val LocalStreamingMarks = staticCompositionLocalOf { StreamingMarks() }

/** What a tap on the mark of a card does: the card counts Last.fm if it did not and the other way round; going back to what the switch says leaves no trace. */
@Composable
internal fun rememberStreamingToggle(): (String) -> Unit {
    val marks = LocalStreamingMarks.current
    val actions = LocalNowPlaying.current.actions
    return { card ->
        val wantOn = !marks.isOn(card)
        val off = StreamingCards.offId(card)
        val on = StreamingCards.onId(card)
        if (wantOn == marks.globalOn) {
            actions.setCardRadar(off, false)
            actions.setCardRadar(on, false)
        } else {
            actions.setCardRadar(if (wantOn) on else off, true)
            actions.setCardRadar(if (wantOn) off else on, false)
        }
    }
}

/** The page as the card [id] shows it: the other way round (see [ListeningStatsUiState.alt]) when the card differs from the switch. */
internal fun ListeningStatsUiState.of(id: String): ListeningStatsUiState = if (id in streamDiff) alt ?: this else this

/**
 * A card of the page; [id] names the card in the remembered "folded" state. [includesStreaming] = false for a card that only knows the turntable (the anniversaries):
 * the others show the mark of Last.fm while the switch is on, because their figures include the streaming.
 */
@Composable
internal fun Card(
    id: String, title: String, defaultCollapsed: Boolean = false, includesStreaming: Boolean = true,
    /** A card made of streaming alone has nothing to leave out: its mark is only a mark. */
    toggleable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val marks = LocalStreamingMarks.current
    // A card made of streaming alone shows only with the switch on, and has nothing to switch.
    val mark = marks.shown && includesStreaming && (toggleable || marks.globalOn)
    val off = toggleable && !marks.isOn(id)
    val toggle = rememberStreamingToggle()
    CollapsibleCard(
        "stats.$id", title, defaultCollapsed,
        trailing = if (mark) { { StreamingIncludedMark(off = off, onClick = if (toggleable) { { toggle(id) } } else null) } } else null,
        content = content,
    )
}

@Composable
private fun PeriodSelector(selected: StatsPeriod, onSelected: (StatsPeriod) -> Unit) {
    val labels = listOf(
        StatsPeriod.Days30 to Res.string.feature_listeningstats_period_30,
        StatsPeriod.Months12 to Res.string.feature_listeningstats_period_12,
        StatsPeriod.All to Res.string.feature_listeningstats_period_all,
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 20.dp)) {
        labels.forEachIndexed { index, (period, label) ->
            SegmentedButton(
                selected = period == selected,
                onClick = { onSelected(period) },
                shape = SegmentedButtonDefaults.itemShape(index, labels.size),
            ) { Text(stringResource(label)) }
        }
    }
}

@Composable
private fun MeasureSelector(selected: StatsMeasure, onSelected: (StatsMeasure) -> Unit) {
    val labels = listOf(
        StatsMeasure.Listens to Res.string.feature_listeningstats_measure_listens,
        StatsMeasure.Hours to Res.string.feature_listeningstats_measure_hours,
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, (measure, label) ->
            SegmentedButton(
                selected = measure == selected,
                onClick = { onSelected(measure) },
                shape = SegmentedButtonDefaults.itemShape(index, labels.size),
            ) { Text(stringResource(label)) }
        }
    }
}

@Composable
private fun GroupingSelector(selected: StatsGrouping, onSelected: (StatsGrouping) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatsGrouping.entries.forEach { grouping ->
            FilterChip(
                selected = grouping == selected,
                onClick = { onSelected(grouping) },
                label = { Text(stringResource(grouping.label())) },
            )
        }
    }
}

private fun StatsGrouping.label(): StringResource = when (this) {
    StatsGrouping.Week -> Res.string.feature_listeningstats_group_week
    StatsGrouping.Month -> Res.string.feature_listeningstats_group_month
    StatsGrouping.Year -> Res.string.feature_listeningstats_group_year
    StatsGrouping.Decade -> Res.string.feature_listeningstats_group_decade
    StatsGrouping.Label -> Res.string.feature_listeningstats_group_label
    StatsGrouping.Genre -> Res.string.feature_listeningstats_group_genre
    StatsGrouping.Format -> Res.string.feature_listeningstats_group_format
    StatsGrouping.Artist -> Res.string.feature_listeningstats_group_artist
    StatsGrouping.Folder -> Res.string.feature_listeningstats_group_folder
}

/** Full name of a group, for the chart detail and the records sheet. */
@Composable
private fun groupTitle(grouping: StatsGrouping, group: StatsGroup): String = when (grouping) {
    StatsGrouping.Week -> stringResource(Res.string.feature_listeningstats_week_of, LocalDate.parse(group.key).format(dayMonth))
    StatsGrouping.Month -> YearMonth.parse(group.key).format(monthYear)
    StatsGrouping.Year -> group.key
    StatsGrouping.Decade -> group.key.toInt().let {
        if (it >= 2000) stringResource(Res.string.feature_listeningstats_decade_2000, it)
        else stringResource(Res.string.feature_listeningstats_decade, (it % 100).toString().padStart(2, '0'))
    }
    StatsGrouping.Format -> stringResource(
        when (FormatCategory.valueOf(group.key)) {
            FormatCategory.SingleLp -> Res.string.feature_listeningstats_format_single_lp
            FormatCategory.DoubleLp -> Res.string.feature_listeningstats_format_double_lp
            FormatCategory.MultiLp -> Res.string.feature_listeningstats_format_multi_lp
            FormatCategory.BoxSet -> Res.string.feature_listeningstats_format_box
            FormatCategory.TenInch -> Res.string.feature_listeningstats_format_ten
            FormatCategory.SevenInch -> Res.string.feature_listeningstats_format_seven
            FormatCategory.Other -> Res.string.feature_listeningstats_format_other
        },
    )
    else -> group.label
}

private fun columnLabel(grouping: StatsGrouping, key: String): String = when (grouping) {
    StatsGrouping.Week -> "${LocalDate.parse(key).dayOfMonth}"
    StatsGrouping.Month -> YearMonth.parse(key).format(monthShort)
    else -> key
}

/** Week columns show the month when it changes, month columns the year. */
private fun columnMarker(grouping: StatsGrouping, groups: List<StatsGroup>, index: Int): String? {
    val key = groups[index].key
    return when (grouping) {
        StatsGrouping.Week -> {
            val date = LocalDate.parse(key)
            val previous = groups.getOrNull(index - 1)?.let { LocalDate.parse(it.key) }
            if (previous == null || previous.month != date.month) date.format(monthShort) else null
        }
        StatsGrouping.Month -> {
            val month = YearMonth.parse(key)
            if (index == 0 || month.monthValue == 1) "${month.year}" else null
        }
        else -> null
    }
}

@Composable
private fun Kpis(state: ListeningStatsUiState, tiles: List<ListeningKpi>, onHistoryClick: (HistoryPeriod) -> Unit) {
    val kpis = state.kpis ?: return
    StatTileGrid(tiles.map { it.tile(kpis, state.extraKpis, state.period, onHistoryClick) }, large = true)
}

/** The tiles that count listens open the history on the same period; the others are not buttons. */
@Composable
private fun ListeningKpi.tile(kpis: StatsKpis, extra: ExtraKpis, period: StatsPeriod, onHistoryClick: (HistoryPeriod) -> Unit): TileData {
    val tile = baseTile(kpis, extra)
    val target = when (this) {
        ListeningKpi.Listens -> when (period) {
            StatsPeriod.Days30 -> HistoryPeriod.Last30Days
            StatsPeriod.Months12 -> HistoryPeriod.Last12Months
            StatsPeriod.All -> HistoryPeriod.All
        }
        ListeningKpi.ListensToday -> HistoryPeriod.Today
        ListeningKpi.ListensThisWeek -> HistoryPeriod.Week
        else -> return tile
    }
    return tile.copy(onClick = { onHistoryClick(target) })
}

@Composable
private fun ListeningKpi.baseTile(kpis: StatsKpis, extra: ExtraKpis): TileData {
    @Composable fun label(id: StringResource) = stringResource(id)
    @Composable fun count(id: PluralStringResource, n: Int) = pluralStringResource(id, n, n)
    return when (this) {
        ListeningKpi.Listens -> TileData(label(Res.string.feature_listeningstats_kpi_listens), formatListenWeight(kpis.listens))
        ListeningKpi.Hours -> TileData(label(Res.string.feature_listeningstats_kpi_hours), formatHours(kpis.hours))
        ListeningKpi.DistinctRecords -> TileData(
            label(Res.string.feature_listeningstats_kpi_records),
            "${kpis.records}",
            if (kpis.collectionShare > 0f && kpis.collectionShare < 0.01f) label(Res.string.feature_listeningstats_kpi_share_small)
            else stringResource(Res.string.feature_listeningstats_kpi_share, (kpis.collectionShare * 100).toInt()),
        )
        ListeningKpi.Streak -> TileData(
            label(Res.string.feature_listeningstats_kpi_streak),
            count(Res.plurals.feature_listeningstats_days, kpis.currentStreak),
            stringResource(Res.string.feature_listeningstats_kpi_best, kpis.bestStreak),
        )
        ListeningKpi.AveragePerDay -> TileData(label(Res.string.feature_listeningstats_kpi_pace), formatListenWeight(extra.averagePerDay), label(Res.string.feature_listeningstats_kpi_pace_note))
        ListeningKpi.TopRecord -> TileData(
            label(Res.string.feature_listeningstats_kpi_top_record),
            extra.topRecord?.let { formatListenWeight(it.listens) } ?: "—",
            extra.topRecord?.record?.title,
        )
        ListeningKpi.TopArtist -> TileData(
            label(Res.string.feature_listeningstats_kpi_top_artist),
            extra.topArtist?.artist?.name ?: "—",
            extra.topArtist?.let { stringResource(Res.string.feature_listeningstats_kpi_listens_note, formatListenWeight(it.listens)) },
        )
        ListeningKpi.TopDecade -> TileData(
            label(Res.string.feature_listeningstats_kpi_top_decade),
            extra.topDecade?.let { stringResource(Res.string.feature_listeningstats_kpi_decade_value, it) } ?: "—",
        )
        ListeningKpi.NeverListened -> TileData(label(Res.string.feature_listeningstats_kpi_never), "${extra.neverListened}")
        ListeningKpi.BestStreak -> TileData(label(Res.string.feature_listeningstats_kpi_best_streak), count(Res.plurals.feature_listeningstats_days, kpis.bestStreak))
        ListeningKpi.ListensToday -> TileData(label(Res.string.feature_listeningstats_kpi_today), formatListenWeight(extra.listensToday))
        ListeningKpi.ListensThisWeek -> TileData(label(Res.string.feature_listeningstats_kpi_week), formatListenWeight(extra.listensThisWeek))
    }
}

@Composable
internal fun RecordRow(position: Int?, stat: RecordStat, value: String, caption: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (position != null) {
            Text(
                "$position",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(28.dp),
            )
        }
        RecordCover(stat.record.cover, null, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)), thumbnail = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stat.record.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stat.record.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (caption != null) Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordsSheet(
    sheet: StatsSheet,
    measure: StatsMeasure,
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
        if (sheet.artistId > 0) {
            Row(Modifier.padding(horizontal = 12.dp)) {
                TextButton(onClick = { onArtistClick(sheet.artistId) }) { Text(stringResource(CoreUiRes.string.core_ui_credited_open_artist)) }
                TextButton(onClick = { onSeparationClick(sheet.artistId) }) { Text(stringResource(CoreUiRes.string.core_ui_credited_separation)) }
            }
        }
        LazyColumn(
            Modifier.navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            items(sheet.records, key = { it.record.releaseId }) { stat ->
                RecordRow(null, stat, valueText(measure, stat.value(measure))) { onRecordClick(stat.record.key) }
            }
        }
    }
}

private enum class DecadeSeries { Both, Listens, Collection }

/** Decades by share of listens (period selector) next to their share of the collection; the toggle shows one or both. */
@Composable
private fun DecadesCard(decades: List<DecadeShare>) {
    var series by rememberSaveable { mutableStateOf(DecadeSeries.Both) }
    val listensColor = MaterialTheme.colorScheme.primary
    val collectionColor = MaterialTheme.colorScheme.tertiary
    val labels = listOf(
        DecadeSeries.Both to Res.string.feature_listeningstats_decades_both,
        DecadeSeries.Listens to Res.string.feature_listeningstats_decades_listens,
        DecadeSeries.Collection to Res.string.feature_listeningstats_decades_collection,
    )
    Card("decades", stringResource(Res.string.feature_listeningstats_decades)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, (value, label) ->
                SegmentedButton(
                    selected = value == series,
                    onClick = { series = value },
                    shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                ) { Text(stringResource(label)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        PairedBars(
            rows = decades.map {
                PairedBar(
                    label = if (it.decade >= 2000) stringResource(Res.string.feature_listeningstats_decade_2000, it.decade)
                    else stringResource(Res.string.feature_listeningstats_decade, (it.decade % 100).toString().padStart(2, '0')),
                    first = it.listenShare,
                    firstText = percentText(it.listenShare),
                    second = it.recordShare,
                    secondText = percentText(it.recordShare),
                )
            },
            showFirst = series != DecadeSeries.Collection,
            showSecond = series != DecadeSeries.Listens,
            firstColor = listensColor,
            secondColor = collectionColor,
        )
        if (series == DecadeSeries.Both) {
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(listensColor, stringResource(Res.string.feature_listeningstats_decades_listens))
                LegendDot(collectionColor, stringResource(Res.string.feature_listeningstats_decades_collection))
            }
        }
        Text(
            stringResource(Res.string.feature_listeningstats_decades_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun percentText(share: Float): String = when {
    share <= 0f -> stringResource(Res.string.feature_listeningstats_percent, 0)
    share < 0.01f -> stringResource(Res.string.feature_listeningstats_percent_small)
    else -> stringResource(Res.string.feature_listeningstats_percent, (share * 100).roundToInt())
}

/** "Andamento nel tempo": a small preview (five most listened artists, shares) and the button for the landscape screen. */
@Composable
private fun TrendCard(trend: Trend?, onOpen: () -> Unit) {
    Card("trendOverTime", stringResource(Res.string.feature_listeningstats_trend_title)) {
        Text(
            stringResource(Res.string.feature_listeningstats_trend_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (trend != null && trend.starts.size >= 2) {
            StackedAreaChart(
                ticks = trend.ticks(detailed = false),
                bands = trend.bands(stringResource(Res.string.feature_listeningstats_trend_others)),
                modifier = Modifier.fillMaxWidth().height(160.dp).padding(top = 12.dp),
            )
        }
        TextButton(onClick = onOpen) { Text(stringResource(Res.string.feature_listeningstats_trend_open)) }
    }
}

/** "Cronologia degli ascolti": a cover per record per day; the record on the turntable sits on today. */
@Composable
private fun ListeningTimeline(state: ListeningStatsUiState, onRecordClick: (String) -> Unit) {
    if (state.timeline.isEmpty()) return
    val marks = LocalStreamingMarks.current
    val toggle = rememberStreamingToggle()
    val playing = LocalNowPlaying.current.nowPlaying
    val events = remember(state.timeline, playing?.instanceKey, state.today) {
        TimelineSources.withPlaying(state.timeline, playing, state.today)
    }
    TimelineCard(
        "stats.timeline", TimelineStyle.Listens, events, onRecordClick, full = TimelineFull(TimelineKind.Listening),
        trailing = if (marks.shown) { { StreamingIncludedMark(off = !marks.isOn("timeline"), onClick = { toggle("timeline") }) } } else null,
    )
}
