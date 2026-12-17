package com.ilsecondodasinistra.discography.core.model

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** The period chips of the listening history. */
sealed interface HistoryPeriod {
    data object All : HistoryPeriod
    data object Today : HistoryPeriod
    data object Week : HistoryPeriod
    data object Last30Days : HistoryPeriod
    data object Last12Months : HistoryPeriod
    data class Year(val year: Int) : HistoryPeriod

    /** Text form for a navigation key. */
    fun encode(): String = when (this) {
        All -> "all"
        Today -> "today"
        Week -> "week"
        Last30Days -> "30d"
        Last12Months -> "12m"
        is Year -> "$year"
    }

    fun contains(date: LocalDate, today: LocalDate): Boolean = when (this) {
        All -> true
        Today -> date == today
        // Same week as the "Ascolti questa settimana" tile: Monday first, up to today.
        Week -> date >= today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) && date <= today
        Last30Days -> date >= today.minusDays(29) && date <= today
        Last12Months -> date >= lastTwelveMonthsStart(today) && date <= today
        is Year -> date.year == year
    }

    companion object {
        /** Anything unknown (or null) is [All]. */
        fun decode(text: String?): HistoryPeriod = when (text) {
            "today" -> Today
            "week" -> Week
            "30d" -> Last30Days
            "12m" -> Last12Months
            else -> text?.toIntOrNull()?.let(::Year) ?: All
        }
    }
}

enum class HistoryWeight { All, Full, Half }

/** A listen with the record it was of; [record] is null when the record left the collection (the log keeps only its release id). */
data class HistoryEntry(val listen: Listen, val record: RecordSummary?)

/** The entries of one day, newest first. */
data class HistoryDay(val date: LocalDate, val entries: List<HistoryEntry>)

/** The listening log as a list: newest first, filtered, grouped by day. Pure. */
object ListeningHistory {
    /** Every listen, newest first, with its record: the copy that was put on, else any copy of the release. */
    fun entries(listens: List<Listen>, records: List<RecordSummary>): List<HistoryEntry> {
        val byKey = records.associateBy { it.key }
        val byRelease = HashMap<Long, RecordSummary>()
        records.forEach { byRelease.putIfAbsent(it.releaseId, it) }
        return listens
            .sortedWith(compareByDescending<Listen> { it.startedAt }.thenByDescending { it.id })
            .map { HistoryEntry(it, byKey[it.instanceKey]?.takeIf { r -> r.releaseId == it.releaseId } ?: byRelease[it.releaseId]) }
    }

    /** The first [count] entries whose record is still in the collection. */
    fun latest(entries: List<HistoryEntry>, count: Int): List<HistoryEntry> = entries.filter { it.record != null }.take(count)

    /** A non-blank [query] keeps the records whose title or artist has each of its words as the beginning of a word, so removed records go. */
    fun filter(
        entries: List<HistoryEntry>,
        period: HistoryPeriod,
        weight: HistoryWeight,
        query: String,
        zone: ZoneId,
        today: LocalDate,
    ): List<HistoryEntry> {
        val tokens = normalize(query).split(' ').filter { it.isNotBlank() }
        return entries.filter { entry ->
            val listen = entry.listen
            period.contains(listen.startTime(zone).toLocalDate(), today) &&
                when (weight) {
                    HistoryWeight.All -> true
                    HistoryWeight.Full -> listen.weight >= 1f
                    HistoryWeight.Half -> listen.weight < 1f
                } &&
                (tokens.isEmpty() || entry.record?.let { r -> normalize("${r.title} ${r.artist}").let { text -> tokens.all { " $it" in text } } } == true)
        }
    }

    /** Consecutive entries of the same day together; [entries] must already be newest first. */
    fun days(entries: List<HistoryEntry>, zone: ZoneId): List<HistoryDay> {
        val days = ArrayList<HistoryDay>()
        for (entry in entries) {
            val date = entry.listen.startTime(zone).toLocalDate()
            val last = days.lastOrNull()
            if (last != null && last.date == date) days[days.lastIndex] = last.copy(entries = last.entries + entry)
            else days += HistoryDay(date, listOf(entry))
        }
        return days
    }

    /** Years with at least one entry, newest first. */
    fun years(entries: List<HistoryEntry>, zone: ZoneId): List<Int> = listeningYears(entries.map { it.listen }, zone)

    private val DIACRITICS = Regex("\\p{Mn}+")
    private val SEPARATORS = Regex("[^\\p{L}\\p{N}]+")

    private fun normalize(text: String): String =
        " " + Normalizer.normalize(text, Normalizer.Form.NFD).replace(DIACRITICS, "").lowercase().replace(SEPARATORS, " ").trim()
}
