package com.ilsecondodasinistra.discography.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class StatsPeriod { Days30, Months12, All }

enum class StatsMeasure { Listens, Hours }

enum class StatsGrouping(val temporal: Boolean) {
    Week(true), Month(true), Year(true),
    Decade(false), Label(false), Genre(false), Format(false), Artist(false), Folder(false),
}

/**
 * One column/bar. [key] identifies the group: ISO date of the week start / "2026-09" / "2026" for
 * temporal groupings, the decade ("1970"), label, genre, [FormatCategory] name, artist id or folder.
 */
data class StatsGroup(val key: String, val label: String, val value: Float, val releaseIds: Set<Long>)

data class StatsKpis(
    val listens: Float,
    val hours: Float,
    val records: Int,
    /** Share of the collection's releases listened to at least once in the period. */
    val collectionShare: Float,
    /** Consecutive days with at least one listen up to today (or yesterday), all time. */
    val currentStreak: Int,
    val bestStreak: Int,
)

enum class TrendBy { Artist, Record }

/** One band of the trend chart: [values] per month of [Trend.months], [total] over the whole history. */
data class TrendSeries(val key: String, val label: String, val values: List<Float>, val total: Float)

/** How long a column of the trend chart is: a day (smoothed over [TREND_WINDOW_DAYS]), a week (from Monday) or a month. */
enum class TrendScale {
    Day, Week, Month;

    companion object {
        /** Columns of the right width for [spanDays] between the first listen and today: days up to ~3 months, weeks up to ~18, then months. */
        fun auto(spanDays: Long): TrendScale = when {
            spanDays <= 92 -> Day
            spanDays <= 548 -> Week
            else -> Month
        }
    }
}

const val TREND_WINDOW_DAYS = 7

/**
 * Listens split in series, biggest first, one value per column ([starts] = first day of each); [others] = everything outside
 * the top, null when nothing is left. [totals] is the 100% of the share chart (for [TrendScale.Day] it covers the last [TREND_WINDOW_DAYS] days).
 */
data class Trend(val scale: TrendScale, val starts: List<LocalDate>, val series: List<TrendSeries>, val others: List<Float>?) {
    val totals: List<Float> = starts.indices.map { i -> series.sumOf { it.values[i].toDouble() }.toFloat() + (others?.get(i) ?: 0f) }
}

data class RecordStat(val record: RecordSummary, val listens: Float, val hours: Float)

data class ArtistStat(val artist: ArtistRef, val listens: Float, val hours: Float)

/** One slice of the gender pie: the records of the period with that [verdict], counted as records or as weighted listens. */
data class GenderSlice(val verdict: GenderVerdict, val value: Float, val records: List<RecordStat>)

/** Women among the records with a known gender (men, women); null when none is known. */
fun femaleShare(slices: List<GenderSlice>): Float? {
    val known = slices.filter { it.verdict != GenderVerdict.Unknown }.sumOf { it.value.toDouble() }
    if (known <= 0.0) return null
    return (slices.firstOrNull { it.verdict == GenderVerdict.Female }?.value ?: 0f) / known.toFloat()
}

/** One slice of the nationality pie: the records with that [nationality], counted as records or as weighted listens. */
data class NationalitySlice(val nationality: Nationality, val value: Float, val records: List<RecordStat>)

/** One slice of the live pie: the records with that [live] state (a studio record is [LiveState.None]), counted as records or as weighted listens. */
data class LiveSlice(val live: LiveState, val value: Float, val records: List<RecordStat>)

/** Live records among all the slices (live, partly live, studio); null when there is nothing. */
fun liveShare(slices: List<LiveSlice>): Float? {
    val total = slices.sumOf { it.value.toDouble() }
    if (total <= 0.0) return null
    return (slices.firstOrNull { it.live == LiveState.Live }?.value ?: 0f) / total.toFloat()
}

/** One slice of the countries pie: [key] is an ISO code, [OverviewStats.OTHERS_KEY] or "" (unknown). */
data class CountrySlice(val key: String, val value: Float, val records: List<RecordStat>)

/** Italian records among the ones with a known nationality (italian, foreign, mixed); null when none is known. */
fun italianShare(slices: List<NationalitySlice>): Float? {
    val known = slices.filter { it.nationality != Nationality.Unknown }.sumOf { it.value.toDouble() }
    if (known <= 0.0) return null
    return (slices.firstOrNull { it.nationality == Nationality.Italian }?.value ?: 0f) / known.toFloat()
}

/**
 * In-memory listening statistics. Listens are counted per release; a record with several
 * genres or main artists counts in each of them.
 */
class ListeningStats(
    listens: List<Listen>,
    records: List<RecordSummary>,
    private val mainArtists: Map<String, List<ArtistRef>>,
    private val zone: ZoneId,
    private val today: LocalDate,
    /** Albums only played in streaming (not in the collection): they take part in what is counted per record, never in what is compared to the collection. */
    streamOnly: List<RecordSummary> = emptyList(),
) {
    private val all = listens
    private val copies = records
    /** One summary per release (copies share the history). */
    private val releases: Map<Long, RecordSummary> = records.groupBy { it.releaseId }.mapValues { it.value.first() }
    /** [releases] and the albums only streamed: what a listen's release id is looked up in. */
    private val known: Map<Long, RecordSummary> = if (streamOnly.isEmpty()) releases else releases + streamOnly.groupBy { it.releaseId }.mapValues { it.value.first() }

    private fun Listen.date(): LocalDate = startTime(zone).toLocalDate()

    private fun Listen.value(measure: StatsMeasure): Float =
        if (measure == StatsMeasure.Listens) weight else listenedMs / HOUR

    fun listens(period: StatsPeriod): List<Listen> {
        val from = when (period) {
            StatsPeriod.Days30 -> today.minusDays(29)
            StatsPeriod.Months12 -> lastTwelveMonthsStart(today)
            StatsPeriod.All -> return all
        }
        return all.filter { it.date() >= from }
    }

    fun kpis(period: StatsPeriod): StatsKpis {
        val listens = listens(period)
        val (current, best) = streaks()
        return StatsKpis(
            listens = listens.sumOf { it.weight.toDouble() }.toFloat(),
            hours = listens.sumOf { it.listenedMs } / HOUR,
            records = listens.mapTo(HashSet()) { it.releaseId }.count { it in known },
            collectionShare = if (releases.isEmpty()) 0f
            else listens.mapTo(HashSet()) { it.releaseId }.count { it in releases }.toFloat() / releases.size,
            currentStreak = current,
            bestStreak = best,
        )
    }

    /** Weighted listens per day over the period (for all time: since the first listen); 0 without listens. */
    fun averagePerDay(period: StatsPeriod): Float {
        val listens = listens(period)
        if (listens.isEmpty()) return 0f
        val days = when (period) {
            StatsPeriod.Days30 -> 30L
            StatsPeriod.Months12 -> ChronoUnit.DAYS.between(lastTwelveMonthsStart(today), today) + 1
            StatsPeriod.All -> ChronoUnit.DAYS.between(listens.minOf { it.date() }, today) + 1
        }
        return listens.sumOf { it.weight.toDouble() }.toFloat() / days.coerceAtLeast(1)
    }

    /** Weighted listens from [from] (included) to today. */
    fun listensSince(from: LocalDate): Float = all.filter { it.date() >= from }.sumOf { it.weight.toDouble() }.toFloat()

    /** Weighted listens today and since Monday. */
    fun listensToday(): Float = listensSince(today)

    fun listensThisWeek(): Float = listensSince(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))

    /** Records of the collection (one per release) never listened to. */
    fun neverListenedCount(): Int = releases.size - all.mapTo(HashSet()) { it.releaseId }.count { it in releases }

    fun groups(grouping: StatsGrouping, measure: StatsMeasure, period: StatsPeriod): List<StatsGroup> {
        val listens = listens(period)
        if (listens.isEmpty()) return emptyList()
        return if (grouping.temporal) temporalGroups(grouping, measure, listens, period) else categoryGroups(grouping, measure, listens)
    }

    private fun temporalGroups(grouping: StatsGrouping, measure: StatsMeasure, listens: List<Listen>, period: StatsPeriod): List<StatsGroup> {
        fun bucket(date: LocalDate): LocalDate = when (grouping) {
            StatsGrouping.Week -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            StatsGrouping.Month -> date.withDayOfMonth(1)
            else -> date.withDayOfYear(1)
        }
        fun next(date: LocalDate): LocalDate = when (grouping) {
            StatsGrouping.Week -> date.plusWeeks(1)
            StatsGrouping.Month -> date.plusMonths(1)
            else -> date.plusYears(1)
        }
        fun key(date: LocalDate): String = when (grouping) {
            StatsGrouping.Week -> date.toString()
            StatsGrouping.Month -> YearMonth.from(date).toString()
            else -> date.year.toString()
        }
        val byBucket = listens.groupBy { bucket(it.date()) }
        val first = when (period) {
            StatsPeriod.Days30 -> bucket(today.minusDays(29))
            StatsPeriod.Months12 -> bucket(lastTwelveMonthsStart(today))
            StatsPeriod.All -> byBucket.keys.min()
        }
        return generateSequence(first) { next(it) }.takeWhile { it <= today }.map { start ->
            val items = byBucket[start].orEmpty()
            StatsGroup(key(start), key(start), items.sumOf { it.value(measure).toDouble() }.toFloat(), items.mapTo(HashSet()) { it.releaseId })
        }.toList()
    }

    /** Groups of a listen as (key, label); temporal keys are those of [temporalGroups]. */
    private fun categoriesOf(listen: Listen, grouping: StatsGrouping): List<Pair<String, String>> {
        if (grouping.temporal) {
            val date = listen.date()
            val key = when (grouping) {
                StatsGrouping.Week -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
                StatsGrouping.Month -> YearMonth.from(date).toString()
                else -> date.year.toString()
            }
            return listOf(key to key)
        }
        val record = known[listen.releaseId] ?: return emptyList()
        return when (grouping) {
            StatsGrouping.Decade -> listOfNotNull(record.decade?.let { "$it" to "$it" })
            StatsGrouping.Label -> listOf(record.label).filter { it.isNotBlank() }.map { it to it }
            StatsGrouping.Genre -> record.genres.distinct().map { it to it }
            StatsGrouping.Format -> listOf(record.formatCategory.name to record.formatCategory.name)
            StatsGrouping.Artist -> mainArtists[record.key].orEmpty().filter { it.id != 0L }.distinctBy { it.id }
                .map { "${it.id}" to it.name }
                .ifEmpty { listOf("name:${record.artist}" to record.artist) }
            StatsGrouping.Folder -> listOf(record.folder to record.folder)
            else -> emptyList()
        }
    }

    private fun categoryGroups(grouping: StatsGrouping, measure: StatsMeasure, listens: List<Listen>): List<StatsGroup> {
        val values = HashMap<Pair<String, String>, Float>()
        val ids = HashMap<Pair<String, String>, MutableSet<Long>>()
        listens.forEach { listen ->
            categoriesOf(listen, grouping).forEach { cat ->
                values[cat] = (values[cat] ?: 0f) + listen.value(measure)
                ids.getOrPut(cat) { HashSet() } += listen.releaseId
            }
        }
        return values.entries
            .sortedWith(compareByDescending<Map.Entry<Pair<String, String>, Float>> { it.value }.thenBy { it.key.second })
            .map { (cat, value) -> StatsGroup(cat.first, cat.second, value, ids.getValue(cat)) }
    }

    /** Records behind one column/bar: only the listens of that group in [period] are counted. */
    fun groupRecords(grouping: StatsGrouping, key: String, measure: StatsMeasure, period: StatsPeriod): List<RecordStat> =
        recordStats(listens(period).filter { listen -> categoriesOf(listen, grouping).any { it.first == key } }, measure)

    private fun recordStats(listens: List<Listen>, measure: StatsMeasure): List<RecordStat> =
        listens.groupBy { it.releaseId }
            .mapNotNull { (id, items) ->
                known[id]?.let { RecordStat(it, items.sumOf { l -> l.weight.toDouble() }.toFloat(), items.sumOf { l -> l.listenedMs } / HOUR) }
            }
            .sortedWith(compareByDescending<RecordStat> { if (measure == StatsMeasure.Listens) it.listens else it.hours }.thenBy { it.record.artist })

    /** Records with their listens in [period], most listened first. */
    fun records(period: StatsPeriod, measure: StatsMeasure): List<RecordStat> = recordStats(listens(period), measure)

    /** Records listened on [date]. */
    fun recordsOn(date: LocalDate): List<RecordStat> = recordStats(all.filter { it.date() == date }, StatsMeasure.Listens)

    /**
     * The records listened in [period] split by [verdicts] (release id → verdict; releases it doesn't know are
     * [GenderVerdict.Unknown]): [byListens] counts the weighted listens, otherwise each record counts once. Empty slices
     * are left out; the order is men, women, unknown.
     */
    fun genderSlices(period: StatsPeriod, verdicts: Map<Long, GenderVerdict>, byListens: Boolean): List<GenderSlice> =
        recordStats(listens(period), StatsMeasure.Listens)
            .groupBy { verdicts[it.record.releaseId] ?: GenderVerdict.Unknown }
            .map { (verdict, stats) -> GenderSlice(verdict, if (byListens) stats.sumOf { it.listens.toDouble() }.toFloat() else stats.size.toFloat(), stats) }
            .sortedBy { it.verdict.ordinal }

    /** Every copy of the collection by gender verdict, to compare with what is listened to (a copy counts once, listens are 0). */
    fun collectionGenderSlices(verdicts: Map<Long, GenderVerdict>): List<GenderSlice> =
        copies.groupBy { verdicts[it.releaseId] ?: GenderVerdict.Unknown }
            .map { (verdict, records) -> GenderSlice(verdict, records.size.toFloat(), records.map { RecordStat(it, 0f, 0f) }) }
            .sortedBy { it.verdict.ordinal }

    private fun sliceValue(stats: List<RecordStat>, byListens: Boolean): Float =
        if (byListens) stats.sumOf { it.listens.toDouble() }.toFloat() else stats.size.toFloat()

    /**
     * The records listened in [period] by the nationality of their artists ([nationalities] by release id, missing = unknown):
     * [byListens] counts the weighted listens, otherwise each record counts once. Empty slices are left out.
     */
    fun nationalitySlices(period: StatsPeriod, nationalities: Map<Long, Nationality>, byListens: Boolean): List<NationalitySlice> =
        recordStats(listens(period), StatsMeasure.Listens)
            .groupBy { nationalities[it.record.releaseId] ?: Nationality.Unknown }
            .map { (nationality, stats) -> NationalitySlice(nationality, sliceValue(stats, byListens), stats) }
            .sortedBy { it.nationality.ordinal }

    /** Every copy of the collection by nationality, to compare with what is listened to (a copy counts once, listens are 0). */
    fun collectionNationalitySlices(nationalities: Map<Long, Nationality>): List<NationalitySlice> =
        copies.groupBy { nationalities[it.releaseId] ?: Nationality.Unknown }
            .map { (nationality, records) -> NationalitySlice(nationality, records.size.toFloat(), records.map { RecordStat(it, 0f, 0f) }) }
            .sortedBy { it.nationality.ordinal }

    /** The records listened in [period] by [RecordSummary.live] (what the catalog says or a person decided): [byListens] counts the weighted listens, else each record once. Empty slices are left out. */
    fun liveSlices(period: StatsPeriod, byListens: Boolean): List<LiveSlice> =
        recordStats(listens(period), StatsMeasure.Listens)
            .groupBy { it.record.live }
            .map { (live, stats) -> LiveSlice(live, sliceValue(stats, byListens), stats) }
            .sortedBy { it.live.ordinal }

    /** Every copy of the collection by live state, to compare with what is listened to (a copy counts once, listens are 0). */
    fun collectionLiveSlices(): List<LiveSlice> =
        copies.groupBy { it.live }
            .map { (live, records) -> LiveSlice(live, records.size.toFloat(), records.map { RecordStat(it, 0f, 0f) }) }
            .sortedBy { it.live.ordinal }

    /**
     * The records listened in [period] by the country of their main artists ([countries] by release id, "" = unknown): a
     * record with artists from several countries counts in each. The first [top] countries, then [OverviewStats.OTHERS_KEY]
     * with all the rest (each record once), then the unknown ones.
     */
    fun countrySlices(period: StatsPeriod, countries: Map<Long, List<String>>, byListens: Boolean, top: Int = OverviewStats.COMPACT_TOP): List<CountrySlice> {
        val stats = recordStats(listens(period), StatsMeasure.Listens)
        val known = stats.flatMap { stat -> countries[stat.record.releaseId].orEmpty().filter { it.isNotEmpty() }.distinct().map { it to stat } }
            .groupBy({ it.first }, { it.second })
            .map { (code, list) -> CountrySlice(code, sliceValue(list, byListens), list) }
            .sortedWith(compareByDescending<CountrySlice> { it.value }.thenBy { it.key })
        val rest = known.drop(top).flatMap { it.records }.distinctBy { it.record.releaseId }
        val unknown = stats.filter { countries[it.record.releaseId].orEmpty().none(String::isNotEmpty) }
        return known.take(top) +
            listOfNotNull(if (rest.isEmpty()) null else CountrySlice(OverviewStats.OTHERS_KEY, sliceValue(rest, byListens), rest)) +
            listOfNotNull(if (unknown.isEmpty()) null else CountrySlice("", sliceValue(unknown, byListens), unknown))
    }

    /** Weekday × hour of the listens in [period]. */
    fun timing(period: StatsPeriod): ListeningTiming = ListeningTiming.of(listens(period), zone)

    /** Records listened in [period] on [day] (null = any) within [hours] (null = any). */
    fun recordsAt(period: StatsPeriod, day: DayOfWeek?, hours: IntRange?): List<RecordStat> =
        recordStats(listens(period).filter { it.startedAt(zone, day, hours) }, StatsMeasure.Listens)

    fun topArtists(period: StatsPeriod, measure: StatsMeasure, limit: Int): List<ArtistStat> =
        categoryGroups(StatsGrouping.Artist, StatsMeasure.Listens, listens(period)).let { byListens ->
            val hours = categoryGroups(StatsGrouping.Artist, StatsMeasure.Hours, listens(period)).associate { it.key to it.value }
            byListens.map { ArtistStat(ArtistRef(it.key.toLongOrNull() ?: 0L, it.label), it.value, hours[it.key] ?: 0f) }
        }.sortedByDescending { if (measure == StatsMeasure.Listens) it.listens else it.hours }.take(limit)

    /**
     * Records with the fewest listens in [period], among those listened at least once in it; on equal
     * listens the one not listened for the longest time first.
     */
    fun leastListened(period: StatsPeriod, limit: Int): List<RecordStat> {
        val inPeriod = listens(period)
        val last = inPeriod.groupBy { it.releaseId }.mapValues { (_, items) -> items.maxOf { it.startedAt } }
        return recordStats(inPeriod, StatsMeasure.Listens)
            .sortedWith(compareBy<RecordStat> { it.listens }.thenBy { last.getValue(it.record.releaseId) })
            .take(limit)
    }

    /** Facts about the whole history (empty without listens), in a fixed order. */
    fun curiosities(): List<ListeningCuriosity> {
        val kpis = kpis(StatsPeriod.All)
        if (kpis.listens == 0f) return emptyList()
        val listened = all.mapTo(HashSet()) { it.releaseId }
        return listOfNotNull(
            records(StatsPeriod.All, StatsMeasure.Listens).firstOrNull()?.let { ListeningCuriosity.MostListened(it.record, it.listens) },
            ListeningCuriosity.Hours(kpis.hours),
            topArtists(StatsPeriod.All, StatsMeasure.Listens, 1).firstOrNull()?.let { ListeningCuriosity.TopArtist(it.artist, it.listens) },
            groups(StatsGrouping.Decade, StatsMeasure.Listens, StatsPeriod.All).firstOrNull()?.key?.toIntOrNull()?.let { ListeningCuriosity.TopDecade(it) },
            kpis.bestStreak.takeIf { it > 1 }?.let { ListeningCuriosity.BestStreak(it) },
            // A tiny share still reads "1%", none at all (only listens of removed records) is left out.
            kpis.collectionShare.takeIf { it > 0 }?.let { ListeningCuriosity.CollectionShare((it * 100).toInt().coerceAtLeast(1)) },
            releases.values.filter { it.releaseId !in listened && it.dateAdded.take(4).toIntOrNull() != null }.minByOrNull { it.dateAdded }?.let { record ->
                runCatching { LocalDate.parse(record.dateAdded.take(10)) }.getOrNull()?.let { ListeningCuriosity.NeverListened(record, it) }
            },
        )
    }

    /** The scale the trend chart uses on its own: it grows with the history (days, then weeks, then months). */
    fun trendAutoScale(): TrendScale {
        if (all.isEmpty()) return TrendScale.Month
        return TrendScale.auto(ChronoUnit.DAYS.between(all.minOf { it.date() }, maxOf(today, all.maxOf { it.date() })))
    }

    /**
     * Listens over the whole history split in the [topN] artists/records by total plus the rest ([Trend.others]),
     * one column per day / week / month ([scale], null = [TrendScale.auto] for the length of the history). A record
     * with several main artists counts in each of them, so the shares are taken on [Trend.totals] (the sum of the
     * series), not on the real total. Days are smoothed over [TREND_WINDOW_DAYS]: a single listen would otherwise be 100% of its day.
     */
    fun trend(by: TrendBy, measure: StatsMeasure, topN: Int, scale: TrendScale? = null): Trend {
        if (all.isEmpty()) return Trend(TrendScale.Month, emptyList(), emptyList(), null)
        val firstDay = all.minOf { it.date() }
        val lastDay = maxOf(today, all.maxOf { it.date() })
        val resolved = scale ?: trendAutoScale()
        fun start(date: LocalDate): LocalDate = when (resolved) {
            TrendScale.Day -> date
            TrendScale.Week -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            TrendScale.Month -> date.withDayOfMonth(1)
        }
        fun next(date: LocalDate): LocalDate = when (resolved) {
            TrendScale.Day -> date.plusDays(1)
            TrendScale.Week -> date.plusWeeks(1)
            TrendScale.Month -> date.plusMonths(1)
        }
        val starts = generateSequence(start(firstDay)) { next(it) }.takeWhile { it <= lastDay }.toList()
        val index = starts.withIndex().associate { it.value to it.index }
        // Sparse: a dense array per artist would be thousands of artists x thousands of days (hundreds of MB with a long Last.fm history).
        val values = HashMap<Pair<String, String>, HashMap<Int, Float>>()
        all.forEach { listen ->
            val cats = when (by) {
                TrendBy.Artist -> categoriesOf(listen, StatsGrouping.Artist)
                TrendBy.Record -> known[listen.releaseId]?.let { listOf("${it.releaseId}" to it.title) }.orEmpty()
            }
            val column = index.getValue(start(listen.date()))
            cats.forEach { cat -> values.getOrPut(cat) { HashMap() }.merge(column, listen.value(measure), Float::plus) }
        }
        fun HashMap<Int, Float>.dense() = FloatArray(starts.size).also { array -> forEach { (column, v) -> array[column] = v } }
        fun FloatArray.shown(): List<Float> =
            if (resolved != TrendScale.Day) toList()
            else {
                // moving sum over the last TREND_WINDOW_DAYS columns
                val out = FloatArray(size)
                var sum = 0.0
                for (i in indices) {
                    sum += this[i]
                    if (i >= TREND_WINDOW_DAYS) sum -= this[i - TREND_WINDOW_DAYS]
                    out[i] = sum.toFloat()
                }
                out.toList()
            }
        val ranked = values.entries
            .map { (cat, sparse) -> Triple(cat, sparse, sparse.values.sum()) }
            .sortedWith(compareByDescending<Triple<Pair<String, String>, HashMap<Int, Float>, Float>> { it.third }.thenBy { it.first.second })
        val shown = ranked.take(topN.coerceAtLeast(1))
        val rest = ranked.drop(shown.size)
        val others = if (rest.isEmpty()) null else FloatArray(starts.size).also { sum -> rest.forEach { r -> r.second.forEach { (column, v) -> sum[column] += v } } }.shown()
        return Trend(resolved, starts, shown.map { (cat, sparse, _) -> TrendSeries(cat.first, cat.second, sparse.dense().shown(), sparse.values.sum()) }, others)
    }

    /** Weight of the listens of each day, all time. */
    fun daily(): Map<LocalDate, Float> =
        all.groupBy { it.date() }.mapValues { (_, items) -> items.sumOf { it.weight.toDouble() }.toFloat() }

    private fun streaks(): Pair<Int, Int> {
        val days = all.mapTo(sortedSetOf()) { it.date() }
        if (days.isEmpty()) return 0 to 0
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        days.forEach { day ->
            val before = previous
            run = if (before != null && before.plusDays(1) == day) run + 1 else 1
            best = maxOf(best, run)
            previous = day
        }
        val last = days.last()
        val current = if (last == today || last == today.minusDays(1)) run else 0
        return current to best
    }

    private companion object {
        const val HOUR = 3_600_000f
    }
}
