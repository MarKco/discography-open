package com.ilsecondodasinistra.discography.core.model

import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit
import kotlin.math.abs

enum class AnniversaryScope { Today, Week, Month }

sealed interface Anniversary {
    val record: RecordSummary
    val yearsAgo: Int

    /** First release of the record (not of the pressing owned). [date] is null when only the month is known. */
    data class Released(override val record: RecordSummary, override val yearsAgo: Int, val date: LocalDate?, val month: Int, val year: Int) : Anniversary

    data class Added(override val record: RecordSummary, override val yearsAgo: Int) : Anniversary

    /** "Un anno fa oggi mettevi su X". */
    data class Listened(override val record: RecordSummary, override val yearsAgo: Int) : Anniversary

    /** The very first listen of the record. */
    data class FirstListen(override val record: RecordSummary, override val yearsAgo: Int) : Anniversary
}

data class Anniversaries(val scope: AnniversaryScope, val items: List<Anniversary>)

/**
 * First-release (`RecordSummary.originalReleased`, never the date of a reissue) and "joined the collection" anniversaries around [today]: the exact day first,
 * then ±3 days, then the whole month. Round anniversaries (every 5 years) come first.
 */
object AnniversaryFinder {

    fun find(
        records: List<RecordSummary>,
        today: LocalDate,
        limit: Int = 8,
        listens: List<Listen> = emptyList(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Anniversaries? = pick(records.flatMap(::candidates) + listenCandidates(records, listens, zone), today, limit)

    /** Only "Lo mettevi su N anni fa" and first-listen anniversaries (the listening statistics page). */
    fun findListening(
        records: List<RecordSummary>,
        today: LocalDate,
        limit: Int = 8,
        listens: List<Listen>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Anniversaries? = pick(listenCandidates(records, listens, zone), today, limit)

    private fun pick(candidates: List<Candidate>, today: LocalDate, limit: Int): Anniversaries? {
        for (scope in AnniversaryScope.entries) {
            val matches = candidates.mapNotNull { it.resolve(scope, today) }
            if (matches.isNotEmpty()) {
                // Sorted first: of a record's anniversaries of one kind, the round (then the oldest) one stays.
                val sorted = matches
                    .sortedWith(compareByDescending<Anniversary> { it.yearsAgo % 5 == 0 }.thenByDescending { it.yearsAgo })
                    .distinctBy { it.record.key to it::class }
                return Anniversaries(scope, sorted.take(limit))
            }
        }
        return null
    }

    /** A date to celebrate: [sourceYear] with [monthDay] (null when only the [month] is known); [build] makes the anniversary once the years are counted. */
    private class Candidate(val sourceYear: Int, val monthDay: MonthDay?, val month: Int, val build: (yearsAgo: Int) -> Anniversary) {
        /**
         * The anniversary if it falls in [scope] around [today]. The years are counted up to the day it falls on, which across
         * New Year is not [today]'s year (2 Jan 1990 seen on 30 Dec 2026 is 37 years on 2 Jan 2027); a date that would be 0 years is not one.
         */
        fun resolve(scope: AnniversaryScope, today: LocalDate): Anniversary? {
            val occurrence = monthDay?.let { nearestOccurrence(it, today) }
            val years = when (scope) {
                AnniversaryScope.Today -> occurrence?.takeIf { it == today }?.let { it.year - sourceYear }
                AnniversaryScope.Week -> occurrence?.takeIf { abs(ChronoUnit.DAYS.between(today, it)) <= 3 }?.let { it.year - sourceYear }
                AnniversaryScope.Month -> if (month == today.monthValue) today.year - sourceYear else null
            }
            return years?.takeIf { it > 0 }?.let(build)
        }
    }

    private fun candidates(record: RecordSummary): List<Candidate> {
        val result = mutableListOf<Candidate>()
        record.originalReleased?.split("-")?.let { parts ->
            val year = parts.getOrNull(0)?.toIntOrNull()
            val month = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 }
            val day = parts.getOrNull(2)?.toIntOrNull()?.takeIf { it in 1..31 }
            if (year != null && month != null) {
                val date = day?.let { runCatching { LocalDate.of(year, month, it) }.getOrNull() }
                result += Candidate(year, date?.let(MonthDay::from), month) { Anniversary.Released(record, it, date, month, year) }
            }
        }
        runCatching { LocalDate.parse(record.dateAdded.take(10)) }.getOrNull()?.let { added ->
            result += Candidate(added.year, MonthDay.from(added), added.monthValue) { Anniversary.Added(record, it) }
        }
        return result
    }

    /** Listening anniversaries (one per listen, plus the first listen of each release). */
    private fun listenCandidates(records: List<RecordSummary>, listens: List<Listen>, zone: ZoneId): List<Candidate> {
        val byRelease = records.associateBy { it.releaseId }
        val dated = listens.mapNotNull { listen ->
            byRelease[listen.releaseId]?.let { it to listen.startTime(zone).toLocalDate() }
        }
        val first = listens.groupBy { it.releaseId }
            .mapValues { (_, items) -> Instant.ofEpochMilli(items.minOf { it.startedAt }).atZone(zone).toLocalDate() }
        return dated.map { (record, date) ->
            val isFirst = first[record.releaseId] == date
            Candidate(date.year, MonthDay.from(date), date.monthValue) { years ->
                if (isFirst) Anniversary.FirstListen(record, years) else Anniversary.Listened(record, years)
            }
        }
    }

    /** The day of [monthDay] closest to [today], this year's, last year's or next year's (29 February falls on the 28th in a common year). */
    private fun nearestOccurrence(monthDay: MonthDay, today: LocalDate): LocalDate {
        val thisYear = monthDay.atYear(today.year)
        return listOf(thisYear, thisYear.minusYears(1), thisYear.plusYears(1)).minBy { abs(ChronoUnit.DAYS.between(today, it)) }
    }
}
