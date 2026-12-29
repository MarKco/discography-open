package com.ilsecondodasinistra.discography.core.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One screen of "Il tuo anno in vinile"; what the time told about has nothing to say about has no screen. */
sealed interface StorySlide {
    /** [covers]: the records most listened to, best first. [until]: the year is not over, the story stops at this day. [from] and [to]: the days told about. */
    data class Intro(val covers: List<RecordSummary>, val until: LocalDate?, val from: LocalDate, val to: LocalDate) : StorySlide

    /** [days]: days with at least one listen; [streak]: the longest run of them. */
    data class Numbers(val listens: Float, val hours: Float, val records: Int, val days: Int, val streak: Int) : StorySlide

    data class TopRecord(val top: RecordStat, val others: List<RecordStat>) : StorySlide

    /** [record]: the record of that artist most listened to. */
    data class TopArtist(val top: ArtistStat, val record: RecordSummary?, val others: List<ArtistStat>) : StorySlide

    /** Genres (biggest first, value = weighted listens) and the decade the music came from most. */
    data class Tastes(val genres: List<StatsGroup>, val decade: Int?) : StorySlide

    /** Weighted listens per month, or per year when the time is long ([byYear]); the usual moment and the fullest day. */
    data class Moments(val columns: List<StoryColumn>, val byYear: Boolean, val day: DayOfWeek?, val part: DayPart?, val recordDay: LocalDate, val recordDayListens: Float) : StorySlide

    /** Records that joined the collection in that time; [favourite] is the one of them listened to most. */
    data class Arrivals(val count: Int, val listened: Int, val favourite: RecordStat?) : StorySlide

    /** The purchase of that time with the biggest saving against today's Discogs value. */
    data class Bargain(val record: RecordSummary, val paidCents: Int, val valueCents: Int, val savedCents: Int) : StorySlide

    data class Streaming(val versus: StreamVersus) : StorySlide

    data class Summary(val numbers: Numbers, val record: RecordSummary?, val artist: String?, val genre: String?, val decade: Int?) : StorySlide
}

/** The listens of the month or year that begins on [start]. */
data class StoryColumn(val start: LocalDate, val value: Float)

/**
 * A stretch of time told in screens. Everything is about the turntable; the streaming only has its own comparison, when [streaming] is given (the Last.fm switch is on).
 * [purchases] are the copies with what was paid and what they are worth (empty = no screen about money).
 */
object VinylStory {
    private const val RUNNERS_UP = 4
    private const val COVERS = 5
    private const val GENRES = 4

    /** Under this many listens the months and the hours say nothing. */
    private const val MOMENTS_MIN_LISTENS = 5

    /** A year by month has 12 columns, "the last 12 months" touch 13 months; more than that and the columns are years. */
    private const val MAX_MONTHS = 13

    /** Discogs' artist for compilations: nobody's favourite. */
    private const val VARIOUS = 194L

    /** The days with something on the turntable, oldest first: a stretch without any has no story. */
    fun days(vinyl: List<Listen>, zone: ZoneId): List<LocalDate> =
        vinyl.filterNot { it.streamed }.map { it.startTime(zone).toLocalDate() }.distinct().sorted()

    /** [days] as given by [VinylStory.days]. */
    fun hasStory(days: List<LocalDate>, span: StorySpan, today: LocalDate): Boolean {
        val range = span.days(today, days.firstOrNull() ?: return false)
        return days.any { it in range }
    }

    fun build(
        span: StorySpan,
        vinyl: List<Listen>,
        records: List<RecordSummary>,
        mainArtists: Map<String, List<ArtistRef>>,
        purchases: List<SpendingItem>,
        streaming: LastfmData?,
        zone: ZoneId,
        today: LocalDate,
    ): List<StorySlide> {
        val range = span.days(today, days(vinyl, zone).firstOrNull() ?: return emptyList())
        val listens = vinyl.filter { !it.streamed && it.startTime(zone).toLocalDate() in range }
        if (listens.isEmpty()) return emptyList()
        val stats = ListeningStats(listens, records, mainArtists, zone, today)
        val all = StatsPeriod.All
        val kpis = stats.kpis(all)
        val daily = stats.daily()
        val top = stats.records(all, StatsMeasure.Listens)
        val artists = stats.topArtists(all, StatsMeasure.Listens, RUNNERS_UP + 2).filter { it.artist.id != VARIOUS }
        val genres = stats.groups(StatsGrouping.Genre, StatsMeasure.Listens, all)
        val decade = stats.groups(StatsGrouping.Decade, StatsMeasure.Listens, all).firstOrNull()?.key?.toIntOrNull()
        val numbers = StorySlide.Numbers(kpis.listens, kpis.hours, kpis.records, daily.size, kpis.bestStreak)
        return listOfNotNull(
            StorySlide.Intro(
                top.map { it.record }.filter { it.cover != null }.take(COVERS),
                today.takeIf { span is StorySpan.Year && it in range && it < range.endInclusive }, range.start, range.endInclusive,
            ),
            numbers,
            top.firstOrNull()?.let { StorySlide.TopRecord(it, top.drop(1).take(RUNNERS_UP)) },
            artists.firstOrNull()?.let { artist ->
                val theirs = top.firstOrNull { stat -> mainArtists[stat.record.key].orEmpty().any { it.id == artist.artist.id && it.name == artist.artist.name } }
                StorySlide.TopArtist(artist, theirs?.record ?: top.firstOrNull { it.record.artist == artist.artist.name }?.record, artists.drop(1).take(RUNNERS_UP))
            },
            genres.takeIf { it.isNotEmpty() }?.let { StorySlide.Tastes(it.take(GENRES), decade) },
            if (kpis.listens >= MOMENTS_MIN_LISTENS) moments(listens, stats, daily, range, zone) else null,
            // "Everything" would call the whole collection a new arrival.
            if (span == StorySpan.Everything) null else arrivals(range, records, top),
            bargain(range.takeIf { span != StorySpan.Everything }, purchases, today),
            streaming?.let { versus(range, listens, it, zone, today) },
            StorySlide.Summary(numbers, top.firstOrNull()?.record, artists.firstOrNull()?.artist?.name, genres.firstOrNull()?.label, decade),
        )
    }

    private fun moments(listens: List<Listen>, stats: ListeningStats, daily: Map<LocalDate, Float>, range: ClosedRange<LocalDate>, zone: ZoneId): StorySlide.Moments? {
        val months = generateSequence(range.start.withDayOfMonth(1)) { it.plusMonths(1) }.takeWhile { it <= range.endInclusive }.take(MAX_MONTHS + 1).toList()
        val byYear = months.size > MAX_MONTHS
        val starts = if (byYear) (range.start.year..range.endInclusive.year).map { LocalDate.of(it, 1, 1) } else months
        val totals = listens.groupBy { it.startTime(zone).toLocalDate().run { if (byYear) withDayOfYear(1) else withDayOfMonth(1) } }
            .mapValues { (_, inside) -> inside.fold(0f) { sum, listen -> sum + listen.weight } }
        // On a tie the first of the days that hold the record.
        val best = daily.entries.sortedBy { it.key }.maxByOrNull { it.value } ?: return null
        val timing = stats.timing(StatsPeriod.All)
        val day = timing.busiestDay
        return StorySlide.Moments(starts.map { StoryColumn(it, totals[it] ?: 0f) }, byYear, day, timing.busiestPart(day), best.key, best.value)
    }

    private fun arrivals(range: ClosedRange<LocalDate>, records: List<RecordSummary>, top: List<RecordStat>): StorySlide.Arrivals? {
        val added = records.filter { record -> PartialDate.parse(record.dateAdded.take(10))?.let { it.start in range } == true }
        if (added.isEmpty()) return null
        val ids = added.mapTo(HashSet()) { it.releaseId }
        val listened = top.filter { it.record.releaseId in ids }
        return StorySlide.Arrivals(added.size, listened.size, listened.firstOrNull())
    }

    /**
     * Prices still to be reviewed are left out: the best deal must not be a misread note. A date known only by its year or month counts when all of it is inside
     * [range]; null = whenever it was bought.
     */
    private fun bargain(range: ClosedRange<LocalDate>?, purchases: List<SpendingItem>, today: LocalDate): StorySlide.Bargain? {
        val inside = purchases.filter { item ->
            val purchase = item.purchase
            purchase != null && !purchase.needsReview && (range == null || purchase.date?.let { it.start in range && it.end in range } == true)
        }
        val best = SpendingStats(inside, today).bargains(SpendingPeriod.All).firstOrNull() ?: return null
        return StorySlide.Bargain(best.record, best.paidCents, best.valueCents ?: return null, best.savedCents ?: return null)
    }

    private fun versus(range: ClosedRange<LocalDate>, vinyl: List<Listen>, data: LastfmData, zone: ZoneId, today: LocalDate): StorySlide.Streaming? {
        val inside = data.copy(listens = data.listens.filter { Instant.ofEpochSecond(it.startedAt).atZone(zone).toLocalDate() in range })
        return LastfmCards.versus(vinyl, inside, StatsPeriod.All, zone, today).takeIf { it.streamSeconds > 0 }?.let { StorySlide.Streaming(it) }
    }
}
