package com.ilsecondodasinistra.discography.core.model

/** One band of [CollectionGrowth]: the records added each year with this genre first on Discogs' list; [genre] null = every other genre together ("Altri"). */
data class GrowthSeries(val genre: String?, val counts: List<Int>)

/**
 * How the collection grew: records added per year (`dateAdded`), split by genre. A record counts once, in its first genre, so the
 * columns add up to the records added that year. [years] runs from the first to the last year with an addition (years without any are 0).
 */
data class CollectionGrowth(val years: List<Int>, val series: List<GrowthSeries>, val totals: List<Int>) {
    /** The year with most additions and how many (the earliest one on a tie). */
    val peak: Pair<Int, Int>?
        get() = totals.indices.maxByOrNull { totals[it] * 10_000 - it }?.let { years[it] to totals[it] }

    /** Top of the vertical axis and the values of its labels (0 included): round numbers that hold [peak]. */
    val axis: Pair<Int, List<Int>>
        get() = niceAxis(totals.maxOrNull() ?: 0)

    companion object {
        const val DEFAULT_TOP = 6

        /** Null when the additions span fewer than two years (nothing to draw a line between). */
        fun of(records: List<RecordSummary>, top: Int = DEFAULT_TOP): CollectionGrowth? {
            val dated = records.mapNotNull { r ->
                r.dateAdded.take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }?.toInt()?.let { it to r.genres.firstOrNull()?.takeIf(String::isNotBlank) }
            }
            if (dated.isEmpty()) return null
            val first = dated.minOf { it.first }
            val last = dated.maxOf { it.first }
            if (last - first < 1) return null
            val years = (first..last).toList()
            val named = dated.mapNotNull { (_, genre) -> genre }.groupingBy { it }.eachCount()
            val shown = named.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).take(top).map { it.key }
            val series = shown.map { genre ->
                GrowthSeries(genre, years.map { y -> dated.count { it.first == y && it.second == genre } })
            }.toMutableList()
            val others = years.map { y -> dated.count { it.first == y && it.second !in shown } }
            if (others.any { it > 0 }) series += GrowthSeries(null, others)
            return CollectionGrowth(years, series, years.map { y -> dated.count { it.first == y } })
        }

        /** Axis for a maximum of [max]: a step of 1, 2 or 5 × 10^k giving at most five labels. */
        fun niceAxis(max: Int): Pair<Int, List<Int>> {
            if (max <= 0) return 1 to listOf(0, 1)
            var step = 1
            while (true) {
                for (m in intArrayOf(1, 2, 5)) {
                    val s = step * m
                    if ((max + s - 1) / s <= 4) {
                        val top = (max + s - 1) / s * s
                        return top to (0..top step s).toList()
                    }
                }
                step *= 10
            }
        }
    }
}
