package com.ilsecondodasinistra.discography.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** What was listened to in a period on the turntable and in streaming: listens (album sessions that count) and time. [estimated] = part of the streaming time is not made of real lengths. */
data class StreamVersus(
    val vinylListens: Float,
    val vinylSeconds: Long,
    val streamListens: Float,
    val streamSeconds: Long,
    val estimated: Boolean,
) {
    val totalSeconds: Long get() = vinylSeconds + streamSeconds
    /** Share of the listening time that was vinyl; null without any time. */
    val vinylShare: Float? get() = totalSeconds.takeIf { it > 0 }?.let { vinylSeconds.toFloat() / it }
}

/** A record of the collection that was streamed before it was added: [firstStream] is the first day of an album session, [added] the day it joined the collection. */
data class StreamedFirst(val record: RecordSummary, val firstStream: LocalDate, val added: LocalDate) {
    val days: Long get() = ChronoUnit.DAYS.between(firstStream, added)
}

/** The comparisons between the turntable and Last.fm. Pure. */
object LastfmCards {
    fun periodStart(period: StatsPeriod, today: LocalDate): LocalDate? = when (period) {
        StatsPeriod.Days30 -> today.minusDays(29)
        StatsPeriod.Months12 -> lastTwelveMonthsStart(today)
        StatsPeriod.All -> null
    }

    fun versus(vinyl: List<Listen>, data: LastfmData, period: StatsPeriod, zone: ZoneId, today: LocalDate): StreamVersus {
        val from = periodStart(period, today)
        fun day(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        val turntable = vinyl.filter { !it.streamed && (from == null || day(it.startedAt) >= from) }
        // Every session counts for the time (a song heard on its own too); only an album listened to counts as a listen.
        val streamed = data.listens.filter { from == null || day(it.startedAt * 1000) >= from }
        return StreamVersus(
            vinylListens = turntable.sumOf { it.weight.toDouble() }.toFloat(),
            vinylSeconds = turntable.sumOf { it.listenedMs } / 1000,
            streamListens = streamed.sumOf { it.weight.toDouble() }.toFloat(),
            streamSeconds = streamed.sumOf { it.seconds },
            estimated = streamed.any { it.estimated },
        )
    }

    /**
     * Records of the collection first heard in streaming at least [minDays] before they were added, the longest wait first. A song heard on its own does not count:
     * the session must have at least [MIN_TRACKS] different tracks of the record.
     */
    fun streamedFirst(data: LastfmData, records: List<RecordSummary>, zone: ZoneId, minDays: Long = 14, limit: Int = 10): List<StreamedFirst> {
        val firstByRelease = HashMap<Long, Long>()
        for (s in data.listens) {
            val id = s.releaseId ?: continue
            if (s.tracks < MIN_TRACKS) continue
            firstByRelease.merge(id, s.startedAt, ::minOf)
        }
        return records.distinctBy { it.releaseId }.mapNotNull { record ->
            val first = firstByRelease[record.releaseId] ?: return@mapNotNull null
            val added = runCatching { LocalDate.parse(record.dateAdded.take(10)) }.getOrNull() ?: return@mapNotNull null
            StreamedFirst(record, Instant.ofEpochSecond(first).atZone(zone).toLocalDate(), added).takeIf { it.days >= minDays }
        }.sortedByDescending { it.days }.take(limit)
    }

    const val MIN_TRACKS = 2
}
