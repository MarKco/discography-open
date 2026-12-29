package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.core.model.lastfmActive
import com.ilsecondodasinistra.discography.core.model.startTime
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.BackgroundWork
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmManager
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmPhase
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmProgress
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmStats
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.model.Anniversaries
import com.ilsecondodasinistra.discography.core.model.AnniversaryFinder
import com.ilsecondodasinistra.discography.core.model.ArtistRef
import com.ilsecondodasinistra.discography.core.model.ArtistStat
import com.ilsecondodasinistra.discography.core.model.CreditedFilter
import com.ilsecondodasinistra.discography.core.model.CreditedStat
import com.ilsecondodasinistra.discography.core.model.DecadeShare
import com.ilsecondodasinistra.discography.core.model.ForgottenRecord
import com.ilsecondodasinistra.discography.core.model.CountrySlice
import com.ilsecondodasinistra.discography.core.model.GenderSlice
import com.ilsecondodasinistra.discography.core.model.GenderVerdict
import com.ilsecondodasinistra.discography.core.model.HistoryEntry
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.model.ListeningHistory
import com.ilsecondodasinistra.discography.core.model.LiveSlice
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.NationalitySlice
import com.ilsecondodasinistra.discography.core.model.recordNationality
import com.ilsecondodasinistra.discography.core.model.LastfmData
import com.ilsecondodasinistra.discography.core.model.StreamingCards
import com.ilsecondodasinistra.discography.core.model.LastfmCards
import com.ilsecondodasinistra.discography.core.model.LastfmFusion
import com.ilsecondodasinistra.discography.core.model.StreamVersus
import com.ilsecondodasinistra.discography.core.model.StreamedFirst
import com.ilsecondodasinistra.discography.core.model.StreamFusion
import com.ilsecondodasinistra.discography.core.model.ListeningCuriosity
import com.ilsecondodasinistra.discography.core.model.ListeningStats
import com.ilsecondodasinistra.discography.core.model.ListeningTiming
import com.ilsecondodasinistra.discography.core.model.RecordStat
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.StatsGroup
import com.ilsecondodasinistra.discography.core.model.StatsGrouping
import com.ilsecondodasinistra.discography.core.model.StatsKpis
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.StatsPeriod
import com.ilsecondodasinistra.discography.core.model.TimelineEvent
import com.ilsecondodasinistra.discography.core.model.TimelineSources
import com.ilsecondodasinistra.discography.core.model.Trend
import com.ilsecondodasinistra.discography.core.model.TrendBy
import com.ilsecondodasinistra.discography.core.model.creditedStats
import com.ilsecondodasinistra.discography.core.model.decadeShares
import com.ilsecondodasinistra.discography.core.model.forgottenRecords
import com.ilsecondodasinistra.discography.core.model.listeningYears
import com.ilsecondodasinistra.discography.core.model.rotating
import com.ilsecondodasinistra.discography.core.model.timingThreshold
import com.ilsecondodasinistra.discography.core.model.yearInFocus
import com.ilsecondodasinistra.discography.core.model.VinylStory
import com.ilsecondodasinistra.discography.core.model.StorySpan
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

data class ListeningStatsUiState(
    val loading: Boolean = true,
    val empty: Boolean = false,
    val period: StatsPeriod = StatsPeriod.Months12,
    val measure: StatsMeasure = StatsMeasure.Listens,
    val grouping: StatsGrouping = StatsGrouping.Month,
    val kpis: StatsKpis? = null,
    /** The last listens of records still in the collection, newest first. */
    val recent: List<HistoryEntry> = emptyList(),
    /** One cover per record per day it was listened to, the whole history (the period chip doesn't change it). */
    val timeline: List<TimelineEvent> = emptyList(),
    val extraKpis: ExtraKpis = ExtraKpis(),
    val groups: List<StatsGroup> = emptyList(),
    val topRecords: List<RecordStat> = emptyList(),
    val topArtists: List<ArtistStat> = emptyList(),
    val daily: Map<LocalDate, Float> = emptyMap(),
    /** Decades by share of listens in the period vs share of the collection. */
    val decades: List<DecadeShare> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    /** The days with something on the turntable, oldest first: what the story can be told about. */
    val vinylDays: List<LocalDate> = emptyList(),
    val sheet: StatsSheet? = null,
    /** Fewest listens in the period (same period selector as the top records). */
    val leastListened: List<RecordStat> = emptyList(),
    /** The few records shown now; "Altri" moves the window ([forgottenTotal] records in all). */
    val forgotten: List<ForgottenRecord> = emptyList(),
    val forgottenTotal: Int = 0,
    val year: YearInVinyl? = null,
    val curiosities: List<ListeningCuriosity> = emptyList(),
    val anniversaries: Anniversaries? = null,
    /** When the listens of the period happened; null until the whole history has enough listens to unlock the card. */
    val timing: ListeningTiming? = null,
    /** The records of the period by the gender of their artists: one each, or weighted by their listens. */
    val genderRecords: List<GenderSlice> = emptyList(),
    val genderListens: List<GenderSlice> = emptyList(),
    /** The whole collection by gender verdict, to compare with the period. */
    val genderCollection: List<GenderSlice> = emptyList(),
    /** Italian / foreign records of the whole collection and of the period (one each, or weighted by their listens). */
    val nationalityCollection: List<NationalitySlice> = emptyList(),
    val nationalityRecords: List<NationalitySlice> = emptyList(),
    val nationalityListens: List<NationalitySlice> = emptyList(),
    /** Live / partly live / studio records of the whole collection and of the period (one each, or weighted by their listens). */
    val liveCollection: List<LiveSlice> = emptyList(),
    val liveRecords: List<LiveSlice> = emptyList(),
    val liveListens: List<LiveSlice> = emptyList(),
    /** The records of the period by the country of their artists. */
    val countryRecords: List<CountrySlice> = emptyList(),
    val countryListens: List<CountrySlice> = emptyList(),
    /**
     * The most listened credited people of the period, for each combination of the two switches of the card; null while the
     * rankings are being computed (shared with Collezione, they may come after the rest of the page).
     */
    val credited: Map<CreditedFilter, List<CreditedStat>>? = null,
    /** The five most listened artists month by month, for the preview of "Andamento nel tempo". */
    val trend: Trend? = null,
    /** The Last.fm switch of the page (top right) and what it shows. */
    val lastfm: LastfmToggle = LastfmToggle(),
    /** Only with Last.fm on: the period on the turntable and in streaming, the albums only streamed, the records streamed before they were added. */
    val streamVersus: StreamVersus? = null,
    val streamOnly: List<RecordStat> = emptyList(),
    val streamedFirst: List<StreamedFirst> = emptyList(),
    /** Cards that differ from the Last.fm switch of the page (the user tapped the mark on them), by the id without `stats.`: they read [alt] instead of this page. */
    val streamDiff: Set<String> = emptySet(),
    /** The same page computed the other way round (with the streaming when the switch is off, without it when on), there only while a card asks for it. */
    val alt: ListeningStatsUiState? = null,
)

/**
 * [available] = a Last.fm user is set in Settings; [enabled] = the statistics include the streaming; [loading] = the history is still being read.
 * [user] is that user; [needsDownload] = there is no history of it on this device yet (the first download is offered, never started by itself: it takes half an hour);
 * [downloading] with its [progress] = the first download is going on.
 */
data class LastfmToggle(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val loading: Boolean = false,
    val user: String = "",
    val needsDownload: Boolean = false,
    val downloading: Boolean = false,
    val progress: LastfmProgress? = null,
    /** The last try did not finish: the offer says so and may be tapped again. */
    val interrupted: Boolean = false,
)

/** The figures only some summary tiles need. */
data class ExtraKpis(
    val averagePerDay: Float = 0f,
    val listensToday: Float = 0f,
    val listensThisWeek: Float = 0f,
    val neverListened: Int = 0,
    /** Top record, artist and decade (by listens) of the period. */
    val topRecord: RecordStat? = null,
    val topArtist: ArtistStat? = null,
    val topDecade: Int? = null,
)

/** "Il tuo anno in vinile" for [year]; [years] are the ones with listens, newest first. */
data class YearInVinyl(
    val year: Int,
    val years: List<Int>,
    val kpis: StatsKpis,
    val topRecord: RecordStat?,
    val topArtist: String?,
    val decade: Int?,
    /** The turntable has listens in that year: the story in screens has something to tell. */
    val hasStory: Boolean = false,
)

/** Records behind a tapped column/bar or calendar day. */
/** [artistId]: the sheet lists the records of a credited person, who has a page of their own. */
data class StatsSheet(val title: String, val records: List<RecordStat>, val artistId: Long = 0)

class ListeningStatsViewModel constructor(
    collection: CollectionRepository,
    listening: ListeningRepository,
    private val preferences: UserPreferencesRepository,
    private val lastfmStats: LastfmStats,
    private val lastfm: LastfmManager,
    private val background: BackgroundWork,
) : ViewModel() {

    private val period = MutableStateFlow(StatsPeriod.Months12)
    private val measure = MutableStateFlow(StatsMeasure.Listens)
    private val grouping = MutableStateFlow(StatsGrouping.Month)
    private val sheet = MutableStateFlow<StatsSheet?>(null)
    private val forgottenPresses = MutableStateFlow(0)
    private val selectedYear = MutableStateFlow<Int?>(null)

    /** What the page is computed from: the way the switch says and, only while a card differs from it, the other way too. */
    private class Snapshots(val main: Snapshot, val alt: Snapshot?)

    private class Snapshot(
        val stats: ListeningStats,
        val listens: List<Listen>,
        val records: List<RecordSummary>,
        val mainArtists: Map<String, List<ArtistRef>>,
        val genders: Map<Long, GenderVerdict>,
        val nationalities: Map<Long, Nationality>,
        val countries: Map<Long, List<String>>,
        val zone: ZoneId,
        val today: LocalDate,
        /** Albums only streamed and what they add (empty while Last.fm is off). */
        val stream: StreamFusion = StreamFusion.Empty,
        /** The streaming history itself (every session, also the ones that are no listen). */
        val lastfm: LastfmData? = null,
        /** The listens of the turntable alone (the anniversaries are about those). */
        val vinylListens: List<Listen> = listens,
    )

    /** The switch of the page and the cards that differ from it. */
    private class Mode(val global: Boolean, val diff: Set<String>)

    private val mode: Flow<Mode> = preferences.preferences.map { p ->
        val global = p.lastfmInStats && p.lastfmActive
        Mode(global, if (!p.lastfmActive) emptySet() else StreamingCards.differing(p.lastfmInStats, p.radarCards))
    }.distinctUntilChanged { a, b -> a.global == b.global && a.diff == b.diff }

    /** The streaming history is needed when the switch is on or some card counts it by itself. */
    private val lastfmOn = preferences.preferences.map { it.lastfmActive && (it.lastfmInStats || StreamingCards.anyOn(it.radarCards)) }.distinctUntilChanged()

    /** The streaming history while the switch is on; null while off or still being read (the page does not wait for it). */
    private val streamData: Flow<LastfmData?> = lastfmStats.whileEnabled(lastfmOn)

    private val snapshot = combine(
        listening.observeListens(),
        collection.observeSummaries(),
        // Read again when records are added or removed (a record added from Discogs counts in the tops right away).
        collection.observeRecordCount().distinctUntilChanged().map { collection.mainArtistsByRecord() },
        // Gender verdicts and the countries of the main artists of each release: both change when MusicBrainz answers about an added record.
        combine(collection.observeGenderVerdicts(), collection.observeReleaseCountries(), ::Pair),
        combine(streamData, mode, ::Pair),
    ) { vinyl, records, collectionArtists, (genders, countries), (streaming, mode) ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val nationalities = countries.mapValues { (_, list) -> recordNationality(list) }
        fun vinylOnly() = Snapshot(ListeningStats(vinyl, records, collectionArtists, zone, today), vinyl, records, collectionArtists, genders, nationalities, countries, zone, today)
        val withStreaming = streaming?.let { data ->
            val stream = LastfmFusion.build(data, records, collectionArtists)
            val listens = if (stream.listens.isEmpty()) vinyl else vinyl + stream.listens
            val mainArtists = if (stream.mainArtists.isEmpty()) collectionArtists else collectionArtists + stream.mainArtists
            Snapshot(ListeningStats(listens, records, mainArtists, zone, today, stream.streamOnly), listens, records, mainArtists, genders, nationalities, countries, zone, today, stream, data, vinyl)
        }
        // The page follows the switch; a card that differs reads the other way, computed only while some card asks for it.
        val withoutStreaming = if (!mode.global || mode.diff.isNotEmpty()) vinylOnly() else null
        val main = if (mode.global) withStreaming ?: vinylOnly() else withoutStreaming ?: vinylOnly()
        val alt = if (mode.diff.isNotEmpty() && withStreaming != null) (if (mode.global) withoutStreaming else withStreaming) else null
        Snapshots(main, alt)
    }.onEach { latest = it.main.stats; latestAlt = it.alt?.stats }
        .flowOn(Dispatchers.Default)

    private class Controls(
        val period: StatsPeriod,
        val measure: StatsMeasure,
        val grouping: StatsGrouping,
        val presses: Int,
        val year: Int?,
    )

    private val controls = combine(
        period, measure, grouping, forgottenPresses, selectedYear,
    ) { p, m, g, presses, year -> Controls(p, m, g, presses, year) }

    /**
     * What doesn't depend on the controls: computed once per change of the data, not at every tap. Kept while the view model
     * lives, so coming back to the page computes nothing.
     */
    private class Fixed(
        val snap: Snapshot,
        val forgotten: List<ForgottenRecord>,
        val vinylDays: List<LocalDate>,
        val daily: Map<LocalDate, Float>,
        val curiosities: List<ListeningCuriosity>,
        val anniversaries: Anniversaries?,
        val timingUnlocked: Boolean,
        val nationalityCollection: List<NationalitySlice>,
        val liveCollection: List<LiveSlice>,
        val genderCollection: List<GenderSlice>,
        val recent: List<HistoryEntry>,
        val trend: Trend,
        val timeline: List<TimelineEvent>,
        val streamedFirst: List<StreamedFirst>,
    )

    private fun fixedOf(snap: Snapshot) =
        Fixed(
            snap = snap,
            forgotten = forgottenRecords(snap.records, snap.listens, snap.zone),
            vinylDays = VinylStory.days(snap.vinylListens, snap.zone),
            daily = snap.stats.daily(),
            curiosities = snap.stats.curiosities(),
            anniversaries = AnniversaryFinder.findListening(snap.records, snap.today, ANNIVERSARIES, snap.vinylListens),
            timingUnlocked = snap.stats.timing(StatsPeriod.All).total >= StatsPeriod.All.timingThreshold(),
            nationalityCollection = snap.stats.collectionNationalitySlices(snap.nationalities),
            liveCollection = snap.stats.collectionLiveSlices(),
            genderCollection = snap.stats.collectionGenderSlices(snap.genders),
            recent = ListeningHistory.latest(ListeningHistory.entries(snap.listens, snap.records + snap.stream.streamOnly), RECENT),
            trend = snap.stats.trend(TrendBy.Artist, StatsMeasure.Listens, TREND_PREVIEW),
            timeline = TimelineSources.listens(ListeningHistory.entries(snap.listens, snap.records + snap.stream.streamOnly), snap.zone),
            streamedFirst = snap.lastfm?.let { LastfmCards.streamedFirst(it, snap.records, snap.zone) }.orEmpty(),
        )

    private class FixedPair(val main: Fixed, val alt: Fixed?)

    private val fixed = snapshot.map { FixedPair(fixedOf(it.main), it.alt?.let(::fixedOf)) }
        .flowOn(Dispatchers.Default).shareIn(viewModelScope, SharingStarted.Lazily, replay = 1)

    // Off the main thread; the sheet is not part of it, so opening one doesn't recompute every card.
    private val content = combine(fixed, controls, mode) { pair, c, mode ->
        contentOf(pair.main, c).copy(streamDiff = mode.diff, alt = pair.alt?.let { contentOf(it, c) })
    }.flowOn(Dispatchers.Default)

    private fun contentOf(fixed: Fixed, c: Controls): ListeningStatsUiState {
        val snap = fixed.snap
        val stats = snap.stats
        val forgotten = fixed.forgotten
        val periodRecords = stats.records(c.period, c.measure)
        return ListeningStatsUiState(
            loading = false,
            empty = snap.listens.isEmpty(),
            period = c.period,
            measure = c.measure,
            grouping = c.grouping,
            kpis = stats.kpis(c.period),
            recent = fixed.recent,
            extraKpis = ExtraKpis(
                averagePerDay = stats.averagePerDay(c.period),
                listensToday = stats.listensToday(),
                listensThisWeek = stats.listensThisWeek(),
                neverListened = stats.neverListenedCount(),
                topRecord = stats.records(c.period, StatsMeasure.Listens).firstOrNull(),
                topArtist = stats.topArtists(c.period, StatsMeasure.Listens, 1).firstOrNull(),
                topDecade = stats.groups(StatsGrouping.Decade, StatsMeasure.Listens, c.period).firstOrNull()?.key?.toIntOrNull(),
            ),
            groups = stats.groups(c.grouping, c.measure, c.period),
            topRecords = periodRecords.take(TOP),
            topArtists = stats.topArtists(c.period, c.measure, TOP),
            daily = fixed.daily,
            decades = decadeShares(stats.groups(StatsGrouping.Decade, StatsMeasure.Listens, c.period), snap.records),
            leastListened = stats.leastListened(c.period, TOP),
            forgotten = forgotten.rotating(snap.today.toEpochDay(), c.presses, FORGOTTEN_COUNT),
            forgottenTotal = forgotten.size,
            year = if (snap.listens.isEmpty()) null else yearInVinyl(snap, c.year),
            curiosities = fixed.curiosities,
            anniversaries = fixed.anniversaries,
            genderRecords = stats.genderSlices(c.period, snap.genders, byListens = false),
            genderListens = stats.genderSlices(c.period, snap.genders, byListens = true),
            genderCollection = fixed.genderCollection,
            nationalityCollection = fixed.nationalityCollection,
            liveCollection = fixed.liveCollection,
            liveRecords = stats.liveSlices(c.period, byListens = false),
            liveListens = stats.liveSlices(c.period, byListens = true),
            nationalityRecords = stats.nationalitySlices(c.period, snap.nationalities, byListens = false),
            nationalityListens = stats.nationalitySlices(c.period, snap.nationalities, byListens = true),
            countryRecords = stats.countrySlices(c.period, snap.countries, byListens = false),
            countryListens = stats.countrySlices(c.period, snap.countries, byListens = true),
            timing = stats.timing(c.period).takeIf { fixed.timingUnlocked },
            trend = fixed.trend,
            timeline = fixed.timeline,
            streamVersus = snap.lastfm?.let { LastfmCards.versus(snap.vinylListens, it, c.period, snap.zone, snap.today) },
            streamOnly = if (snap.lastfm == null) emptyList() else periodRecords.filter { LastfmFusion.isStreamKey(it.record.key) }.take(TOP),
            streamedFirst = fixed.streamedFirst,
            today = snap.today,
            vinylDays = fixed.vinylDays,
        )
    }

    /** The "Accreditati" cards: their rankings are shared with Collezione and may arrive after the rest of the page. */
    private class CreditedPair(val main: Map<CreditedFilter, List<CreditedStat>>, val alt: Map<CreditedFilter, List<CreditedStat>>?)

    private val credited: Flow<CreditedPair?> = combine(fixed, controls, collection.observeCreditedPeople()) { pair, c, people ->
        fun of(fixed: Fixed): Map<CreditedFilter, List<CreditedStat>> {
            val periodRecords = fixed.snap.stats.records(c.period, c.measure)
            return people.mapValues { (_, list) -> creditedStats(list, periodRecords, c.measure, TOP) }
        }
        CreditedPair(of(pair.main), pair.alt?.let(::of))
    }.flowOn(Dispatchers.Default)

    private val toggle: Flow<LastfmToggle> = combine(preferences.preferences, lastfmStats.data, lastfm.status) { prefs, data, status ->
        val available = prefs.lastfmActive
        LastfmToggle(
            available = available,
            enabled = prefs.lastfmInStats && available,
            loading = (prefs.lastfmInStats || StreamingCards.anyOn(prefs.radarCards)) && available && data == null,
            user = prefs.lastfmUser,
            // Only offered when this build can talk to Last.fm at all.
            needsDownload = lastfm.hasKey && status.needsDownload(prefs.lastfmUser),
            // Only the FIRST download has a card: a quiet update (after a toggle, at app start, every 12 h) must not flash a progress bar at the top of the page.
            downloading = status.running && status.phase == LastfmPhase.Downloading && !status.hasHistoryOf(prefs.lastfmUser),
            progress = status.progress,
            interrupted = status.problem != null,
        )
    }.distinctUntilChanged()

    val uiState: StateFlow<ListeningStatsUiState> = combine(content, credited.onStart { emit(null) }, sheet, toggle) { content, credited, sheet, toggle ->
        content.copy(credited = credited?.main, sheet = sheet, lastfm = toggle, alt = content.alt?.copy(credited = credited?.alt, lastfm = toggle))
    }.stateIn(viewModelScope, SharingStarted.Lazily, ListeningStatsUiState())

    private fun yearInVinyl(snap: Snapshot, chosen: Int?): YearInVinyl {
        val years = listeningYears(snap.listens, snap.zone).ifEmpty { listOf(snap.today.year) }
        val year = chosen?.takeIf { it in years }
            ?: yearInFocus(snap.listens, snap.today, snap.zone).takeIf { it in years }
            ?: years.first()
        val ofYear = snap.listens.filter { it.startTime(snap.zone).year == year }
        val stats = ListeningStats(ofYear, snap.records, snap.mainArtists, snap.zone, snap.today, snap.stream.streamOnly)
        return YearInVinyl(
            year = year,
            years = years,
            kpis = stats.kpis(StatsPeriod.All),
            topRecord = stats.records(StatsPeriod.All, StatsMeasure.Listens).firstOrNull(),
            topArtist = stats.topArtists(StatsPeriod.All, StatsMeasure.Listens, 1).firstOrNull()?.artist?.name,
            decade = stats.groups(StatsGrouping.Decade, StatsMeasure.Listens, StatsPeriod.All).firstOrNull()?.key?.toIntOrNull(),
            hasStory = VinylStory.hasStory(VinylStory.days(snap.vinylListens, snap.zone), StorySpan.Year(year), snap.today),
        )
    }

    /** Last computed stats, to fill the sheet of a tapped group or day. */
    @Volatile
    private var latest: ListeningStats? = null

    /** The same computed the other way round, for the sheets of the cards that differ from the switch. */
    @Volatile
    private var latestAlt: ListeningStats? = null

    private fun statsFor(alt: Boolean) = if (alt) latestAlt ?: latest else latest

    fun setPeriod(value: StatsPeriod) { period.value = value }
    fun setMeasure(value: StatsMeasure) { measure.value = value }
    fun setGrouping(value: StatsGrouping) { grouping.value = value }

    fun openGroup(title: String, group: StatsGroup, alt: Boolean = false) {
        val s = statsFor(alt) ?: return
        sheet.value = StatsSheet(title, s.groupRecords(grouping.value, group.key, measure.value, period.value))
    }

    fun openDay(title: String, date: LocalDate, alt: Boolean = false) {
        val s = statsFor(alt) ?: return
        sheet.value = StatsSheet(title, s.recordsOn(date))
    }

    /** Records listened in the current period on [day] (null = any) within [hours] (null = any). */
    fun openTiming(title: String, day: DayOfWeek?, hours: IntRange?, alt: Boolean = false) {
        val s = statsFor(alt) ?: return
        sheet.value = StatsSheet(title, s.recordsAt(period.value, day, hours))
    }

    /** Records of a slice of the gender, nationality or countries pies. */
    fun openRecords(title: String, records: List<RecordStat>) {
        sheet.value = StatsSheet(title, records)
    }

    /** Records of one credited person that were listened to in the period. */
    fun openCredited(stat: CreditedStat) {
        sheet.value = StatsSheet(stat.person.name, stat.records, stat.person.id)
    }

    fun closeSheet() { sheet.value = null }

    /** "Altri" in Dimenticati. */
    fun moreForgotten() { forgottenPresses.value += 1 }

    fun setYear(year: Int) { selectedYear.value = year }

    /** The Last.fm switch on top of the page. */
    fun setLastfm(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setLastfmInStats(enabled)
            // The switch decides for every card again.
            preferences.clearStreamingCards()
        }
    }

    /** The offer "Scarica la cronologia": the user asked, so the first download starts and the statistics will include it when it is there. */
    fun downloadLastfm() {
        viewModelScope.launch {
            preferences.setLastfmInStats(true)
            preferences.clearStreamingCards()
            background.enqueueLastfm(manual = true)
        }
    }

    private companion object {
        const val TOP = 10
        const val RECENT = 5
        const val TREND_PREVIEW = 5
        const val FORGOTTEN_COUNT = 4
        const val ANNIVERSARIES = 6
    }
}
