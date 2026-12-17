package com.ilsecondodasinistra.discography.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A record to rediscover; [lastListen] is null when it was never listened. */
data class ForgottenRecord(val record: RecordSummary, val lastListen: LocalDate?)

/**
 * Never listened records first (longest in the collection first), then the ones not
 * listened for the longest time. One entry per release.
 */
fun forgottenRecords(records: List<RecordSummary>, listens: List<Listen>, zone: ZoneId = ZoneId.systemDefault()): List<ForgottenRecord> {
    val last = listens.groupBy { it.releaseId }
        .mapValues { (_, items) -> Instant.ofEpochMilli(items.maxOf { it.startedAt }).atZone(zone).toLocalDate() }
    val releases = records.distinctBy { it.releaseId }
    val never = releases.filter { it.releaseId !in last }.sortedBy { it.dateAdded }.map { ForgottenRecord(it, null) }
    val old = releases.filter { it.releaseId in last }.sortedBy { last.getValue(it.releaseId) }
        .map { ForgottenRecord(it, last.getValue(it.releaseId)) }
    return never + old
}

/** [count] items starting from a position that moves every day and with every "Altri". */
fun <T> List<T>.rotating(day: Long, presses: Int, count: Int): List<T> {
    if (isEmpty()) return emptyList()
    val start = ((day * count + presses.toLong() * count) % size).toInt()
    return (0 until minOf(count, size)).map { this[(start + it) % size] }
}

/** Listens needed in the current year before "your year in vinyl" shows it instead of the previous one. */
const val YEAR_IN_FOCUS_MIN_LISTENS = 5

/** The current year, unless it has too few listens and the previous year has some. */
fun yearInFocus(listens: List<Listen>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Int {
    val byYear = listens.groupBy { it.startTime(zone).year }
    return if ((byYear[today.year]?.size ?: 0) < YEAR_IN_FOCUS_MIN_LISTENS && byYear.containsKey(today.year - 1)) today.year - 1 else today.year
}

/** Years with at least one listen, newest first. */
fun listeningYears(listens: List<Listen>, zone: ZoneId = ZoneId.systemDefault()): List<Int> =
    listens.map { it.startTime(zone).year }.distinct().sortedDescending()

/** Facts about the listening history, each one a candidate for a "curiosity" line. */
sealed interface ListeningCuriosity {
    data class MostListened(val record: RecordSummary, val listens: Float) : ListeningCuriosity
    data class Hours(val hours: Float) : ListeningCuriosity
    data class TopArtist(val artist: ArtistRef, val listens: Float) : ListeningCuriosity
    data class TopDecade(val decade: Int) : ListeningCuriosity
    data class BestStreak(val days: Int) : ListeningCuriosity
    data class CollectionShare(val percent: Int) : ListeningCuriosity

    /** The record that has been in the collection the longest without ever being listened. */
    data class NeverListened(val record: RecordSummary, val since: LocalDate) : ListeningCuriosity
}
