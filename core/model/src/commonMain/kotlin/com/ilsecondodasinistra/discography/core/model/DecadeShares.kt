package com.ilsecondodasinistra.discography.core.model

/** One decade of the listens vs collection comparison; shares are fractions (0..1) of each total. */
data class DecadeShare(
    val decade: Int,
    val listens: Float,
    val listenShare: Float,
    val records: Int,
    val recordShare: Float,
)

/**
 * Decades by share of listens ([listenGroups] = `groups(Decade, Listens, period)`) next to their share of
 * [records] (records with no year are left out of both). Oldest decade first.
 */
fun decadeShares(listenGroups: List<StatsGroup>, records: List<RecordSummary>): List<DecadeShare> {
    val listens = listenGroups.mapNotNull { g -> g.key.toIntOrNull()?.let { it to g.value } }.toMap()
    val counts = records.mapNotNull { it.decade }.groupingBy { it }.eachCount()
    val listenTotal = listens.values.sum()
    val recordTotal = counts.values.sum()
    return (listens.keys + counts.keys).sorted().map { decade ->
        val l = listens[decade] ?: 0f
        val r = counts[decade] ?: 0
        DecadeShare(
            decade = decade,
            listens = l,
            listenShare = if (listenTotal > 0f) l / listenTotal else 0f,
            records = r,
            recordShare = if (recordTotal > 0) r.toFloat() / recordTotal else 0f,
        )
    }
}
