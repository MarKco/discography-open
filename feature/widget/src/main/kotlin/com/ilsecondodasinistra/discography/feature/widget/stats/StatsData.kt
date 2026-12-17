package com.ilsecondodasinistra.discography.feature.widget.stats

import com.ilsecondodasinistra.discography.core.model.DeepLinkTarget
import android.content.Context
import com.ilsecondodasinistra.discography.core.model.ListeningCuriosity
import com.ilsecondodasinistra.discography.core.model.ListeningStats
import com.ilsecondodasinistra.discography.core.model.StatsGrouping
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.StatsPeriod
import com.ilsecondodasinistra.discography.core.ui.formatHours
import com.ilsecondodasinistra.discography.feature.widget.decadeText
import com.ilsecondodasinistra.discography.feature.widget.elapsedText
import com.ilsecondodasinistra.discography.feature.widget.listensText
import androidx.annotation.StringRes
import com.ilsecondodasinistra.discography.core.data.RecordQuery
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.TopArtists
import com.ilsecondodasinistra.discography.feature.widget.R
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.random.Random

/** Cycled in this order by the "next" button; [horizontal] charts have long labels. */
internal enum class StatsChart(@StringRes val title: Int, val horizontal: Boolean) {
    Decades(R.string.widget_stats_chart_decades, horizontal = false),
    Genres(R.string.widget_stats_chart_genres, horizontal = true),
    Arrivals(R.string.widget_stats_chart_arrivals, horizontal = false),
    Formats(R.string.widget_stats_chart_formats, horizontal = true),
    Ratings(R.string.widget_stats_chart_ratings, horizontal = false),
    Labels(R.string.widget_stats_chart_labels, horizontal = true),
    Styles(R.string.widget_stats_chart_styles, horizontal = true),
}

internal data class ChartEntry(val label: String, val value: Int)

internal data class Curiosity(val text: String, val target: DeepLinkTarget)

internal data class CollectionStats(
    val summary: String,
    val charts: Map<StatsChart, List<ChartEntry>>,
    val curiosities: List<Curiosity>,
) {
    /** The chart advances by one every day and on every button press. */
    fun chartFor(day: Long, presses: Int): StatsChart {
        val available = StatsChart.entries.filter { charts[it].orEmpty().isNotEmpty() }.ifEmpty { StatsChart.entries }
        return available[((day + presses) % available.size).toInt()]
    }

    /** Two curiosities, reshuffled every day and on every button press. */
    fun curiositiesFor(day: Long, presses: Int): List<Curiosity> =
        curiosities.shuffled(Random(day * 1_000 + presses)).take(2)

    companion object {
        private const val TOP = 6

        fun from(
            context: Context,
            all: List<RecordSummary>,
            top: TopArtists,
            today: LocalDate = LocalDate.now(),
            listening: ListeningStats? = null,
        ): CollectionStats {
            val numbers = NumberFormat.getIntegerInstance(Locale.ITALIAN)
            val artists = all.map { RecordQuery.artistSortKey(it.artist) }.distinct().size
            return CollectionStats(
                summary = context.getString(
                    R.string.widget_stats_summary,
                    numbers.format(all.size), numbers.format(all.sumOf { it.discCount }), numbers.format(artists),
                ),
                charts = charts(context, all),
                curiosities = curiosities(context, all, top, today) + listening?.let { listeningCuriosities(context, it, today) }.orEmpty(),
            )
        }

        private fun charts(context: Context, all: List<RecordSummary>): Map<StatsChart, List<ChartEntry>> {
            fun top(values: List<String>) = values.groupingBy { it }.eachCount().entries
                .sortedByDescending { it.value }.take(TOP).map { ChartEntry(it.key, it.value) }

            val decades = all.mapNotNull { it.decade }.groupingBy { it }.eachCount().toSortedMap()
                .map { (decade, count) -> ChartEntry(context.getString(R.string.widget_stats_decade, decade % 100), count) }
            val arrivalsByYear = all.mapNotNull { it.addedYear }.groupingBy { it }.eachCount()
            // Every year between the first and the last arrival, empty years included.
            val arrivals = if (arrivalsByYear.isEmpty()) emptyList() else
                (arrivalsByYear.keys.min()..arrivalsByYear.keys.max()).map { year ->
                    ChartEntry(context.getString(R.string.widget_stats_year, year % 100), arrivalsByYear[year] ?: 0)
                }
            val ratings = all.mapNotNull { it.rating }.filter { it in 1..5 }.groupingBy { it }.eachCount()
            return mapOf(
                StatsChart.Decades to decades,
                StatsChart.Genres to top(all.flatMap { it.genres }),
                StatsChart.Arrivals to arrivals,
                StatsChart.Formats to top(all.map { context.getString(it.formatCategory.label) }),
                StatsChart.Ratings to if (ratings.isEmpty()) emptyList() else
                    (1..5).map { ChartEntry(context.getString(R.string.widget_stats_rating, it), ratings[it] ?: 0) },
                StatsChart.Labels to top(all.map { it.label }.filter { it.isNotBlank() && !it.startsWith("Not On Label") }),
                StatsChart.Styles to top(all.flatMap { it.styles }),
            )
        }

        /** Only when there is listening history; they join the collection curiosities. */
        private fun listeningCuriosities(context: Context, stats: ListeningStats, today: LocalDate): List<Curiosity> {
            val res = context.resources
            return stats.curiosities().map { c ->
                when (c) {
                    is ListeningCuriosity.MostListened ->
                        Curiosity(context.getString(R.string.widget_stats_most_listened, c.record.title, context.listensText(c.listens)), DeepLinkTarget.Record(c.record.key))
                    is ListeningCuriosity.Hours ->
                        Curiosity(context.getString(R.string.widget_stats_listening_hours, formatHours(c.hours)), DeepLinkTarget.Stats)
                    is ListeningCuriosity.TopArtist -> Curiosity(
                        context.getString(R.string.widget_stats_most_listened_artist, c.artist.name, context.listensText(c.listens)),
                        if (c.artist.id != 0L) DeepLinkTarget.Artist(c.artist.id) else DeepLinkTarget.Stats,
                    )
                    is ListeningCuriosity.TopDecade ->
                        Curiosity(context.getString(R.string.widget_stats_most_listened_decade, context.decadeText(c.decade)), DeepLinkTarget.Stats)
                    is ListeningCuriosity.BestStreak ->
                        Curiosity(res.getQuantityString(R.plurals.widget_stats_best_streak, c.days, c.days), DeepLinkTarget.Stats)
                    is ListeningCuriosity.CollectionShare ->
                        Curiosity(context.getString(R.string.widget_stats_listened_share, c.percent), DeepLinkTarget.Stats)
                    is ListeningCuriosity.NeverListened ->
                        Curiosity(context.getString(R.string.widget_stats_never_listened, c.record.title, context.elapsedText(c.since, today)), DeepLinkTarget.Record(c.record.key))
                }
            }
        }

        private fun curiosities(context: Context, all: List<RecordSummary>, top: TopArtists, today: LocalDate): List<Curiosity> {
            val res = context.resources
            // Title only: with the artist most lines would not fit the widget.
            fun RecordSummary.display() = title
            fun RecordSummary.target() = DeepLinkTarget.Record(key)
            val byAdded = all.filter { it.addedYear != null }.sortedBy { it.dateAdded }
            val rated = all.mapNotNull { it.rating }.filter { it in 1..5 }
            val arrivalsByYear = all.mapNotNull { it.addedYear }.groupingBy { it }.eachCount()

            return listOfNotNull(
                top.main?.let {
                    Curiosity(res.getQuantityString(R.plurals.widget_stats_top_artist, it.recordCount, it.artist.name, it.recordCount), DeepLinkTarget.Artist(it.artist.id))
                },
                byAdded.lastOrNull()?.let { Curiosity(context.getString(R.string.widget_stats_latest, it.display()), it.target()) },
                all.mapNotNull { r -> r.releaseYear?.let { r to it } }.minByOrNull { it.second }?.let { (record, year) ->
                    Curiosity(context.getString(R.string.widget_stats_oldest, record.display(), year), record.target())
                },
                byAdded.firstOrNull()?.let {
                    val years = today.year - (it.addedYear ?: today.year)
                    val text = if (years <= 0) context.getString(R.string.widget_stats_first_arrival_recent, it.display())
                    else res.getQuantityString(R.plurals.widget_stats_first_arrival, years, years, it.display())
                    Curiosity(text, it.target())
                },
                top.credited?.let {
                    Curiosity(res.getQuantityString(R.plurals.widget_stats_credited, it.recordCount, it.artist.name, it.recordCount), DeepLinkTarget.Artist(it.artist.id))
                },
                recurringTrack(all)?.let { (title, count) ->
                    Curiosity(res.getQuantityString(R.plurals.widget_stats_track, count, title, count), DeepLinkTarget.Home)
                },
                all.map { it.label }.filter { it.isNotBlank() && !it.startsWith("Not On Label") }
                    .groupingBy { it }.eachCount().maxByOrNull { it.value }?.let { (label, count) ->
                        Curiosity(res.getQuantityString(R.plurals.widget_stats_label, count, label, count), DeepLinkTarget.Home)
                    },
                arrivalsByYear.maxByOrNull { it.value }?.let { (year, count) ->
                    Curiosity(res.getQuantityString(R.plurals.widget_stats_best_year, count, count, year), DeepLinkTarget.Home)
                },
                all.filter { it.discCount > 1 }.maxByOrNull { it.discCount }?.let {
                    Curiosity(res.getQuantityString(R.plurals.widget_stats_biggest_box, it.discCount, it.discCount, it.display()), it.target())
                },
                all.maxByOrNull { it.trackTitles.size }?.takeIf { it.trackTitles.isNotEmpty() }?.let {
                    Curiosity(res.getQuantityString(R.plurals.widget_stats_most_tracks, it.trackTitles.size, it.trackTitles.size, it.display()), it.target())
                },
                rated.takeIf { it.isNotEmpty() }?.let {
                    val five = it.count { rating -> rating == 5 }
                    val average = String.format(Locale.ITALIAN, "%.1f", it.average())
                    Curiosity(res.getQuantityString(R.plurals.widget_stats_five_stars, five, five, average), DeepLinkTarget.Home)
                },
                all.mapNotNull { it.decade }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.let { (decade, _) ->
                    val count = arrivalsByYear[today.year] ?: 0
                    Curiosity(res.getQuantityString(R.plurals.widget_stats_this_year, count, count, today.year, decade % 100), DeepLinkTarget.Home)
                },
            )
        }

        /**
         * The track title found on most different albums (several pressings of the same album
         * count once), ignoring generic titles like "Intro".
         */
        private fun recurringTrack(all: List<RecordSummary>): Pair<String, Int>? {
            val albumsByTrack = mutableMapOf<String, MutableSet<String>>()
            val display = mutableMapOf<String, String>()
            all.forEach { record ->
                val album = normalize(record.title)
                record.trackTitles.forEach { title ->
                    val key = normalize(title)
                    if (key.length < 3 || key in GENERIC_TRACKS) return@forEach
                    albumsByTrack.getOrPut(key) { mutableSetOf() } += album
                    display.getOrPut(key) { title.trim() }
                }
            }
            return albumsByTrack.maxByOrNull { it.value.size }
                ?.takeIf { it.value.size >= 2 }
                ?.let { display.getValue(it.key) to it.value.size }
        }

        private fun normalize(title: String) = title.lowercase()
            .replace(Regex("""[(\[].*?[)\]]"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        private val GENERIC_TRACKS = setOf(
            "intro", "outro", "untitled", "interlude", "reprise", "prelude", "overture", "finale",
            "hidden track", "bonus track", "introduction", "epilogue", "prologue", "theme", "coda",
        )
    }
}

private val RecordSummary.addedYear: Int? get() = dateAdded.take(4).toIntOrNull()

private val RecordSummary.releaseYear: Int? get() = originalYear ?: year

private val FormatCategory.label: Int
    get() = when (this) {
        FormatCategory.SingleLp -> R.string.widget_stats_format_single
        FormatCategory.DoubleLp -> R.string.widget_stats_format_double
        FormatCategory.MultiLp -> R.string.widget_stats_format_multi
        FormatCategory.BoxSet -> R.string.widget_stats_format_box
        FormatCategory.TenInch -> R.string.widget_stats_format_ten
        FormatCategory.SevenInch -> R.string.widget_stats_format_seven
        FormatCategory.Other -> R.string.widget_stats_format_other
    }
