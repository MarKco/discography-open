package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate
import java.time.ZoneId

/** Where the events of each timeline come from. Pure. */
object TimelineSources {
    fun item(record: RecordSummary, count: Int = 1, kind: PurchaseKind? = null, playing: Boolean = false, half: Boolean = false, streamed: Boolean = false) =
        TimelineItem(record.key, record.title, record.artist, record.cover?.thumbPath, count, kind, playing, record.releaseId, half, streamed = streamed)

    /** Every record on the day it joined the collection. */
    fun added(records: List<RecordSummary>): List<TimelineEvent> = records.mapNotNull { record ->
        runCatching { LocalDate.parse(record.dateAdded.take(10)) }.getOrNull()
            ?.let { TimelineEvent(PartialDate.of(it), item(record)) }
    }

    /** Every record on its first release, as precisely as that is known (a year-only date stays a year). */
    fun released(records: List<RecordSummary>): List<TimelineEvent> = records.mapNotNull { record ->
        val date = record.originalReleased?.let(PartialDate::parse)
            ?: (record.originalYear ?: record.year)?.takeIf { it in 1000..9999 }?.let { PartialDate(it) }
        date?.let { TimelineEvent(it, item(record)) }
    }

    /** The copies bought, by the date of the purchase; [Purchases.undated] are those with a purchase row but no date. */
    class Purchases(val events: List<TimelineEvent>, val undated: List<TimelineItem>)

    fun purchases(records: List<RecordSummary>, purchases: Map<String, Purchase>): Purchases {
        val events = ArrayList<TimelineEvent>()
        val undated = ArrayList<TimelineItem>()
        for (record in records) {
            val purchase = purchases[record.key] ?: continue
            val item = item(record, kind = purchase.kind)
            val date = purchase.date
            if (date != null) events += TimelineEvent(date, item) else undated += item
        }
        return Purchases(events, undated)
    }

    /**
     * One cover per record per day, with how many times it was put on that day; [TimelineItem.half] when all of them were half listens.
     * A record that left the collection stays as a grey, empty placeholder ([TimelineItem.removed]): the listen did happen.
     */
    fun listens(entries: List<HistoryEntry>, zone: ZoneId): List<TimelineEvent> {
        data class Slot(val day: LocalDate, val releaseId: Long, val streamed: Boolean)
        val slots = LinkedHashMap<Slot, MutableList<HistoryEntry>>()
        entries.sortedBy { it.listen.startedAt }.forEach {
            slots.getOrPut(Slot(it.listen.startTime(zone).toLocalDate(), it.listen.releaseId, it.listen.streamed)) { ArrayList() } += it
        }
        return slots.map { (slot, group) ->
            val half = group.all { it.listen.weight < 1f }
            val record = group.firstNotNullOfOrNull { it.record }
            val item = if (record != null) item(record, count = group.size, half = half, streamed = slot.streamed)
            else TimelineItem("", "", "", null, group.size, releaseId = slot.releaseId, half = half, removed = true)
            TimelineEvent(PartialDate.of(slot.day), item)
        }
    }

    /** The record on the turntable is marked on [today] (its cover there already, or a new one: the listen is only logged when it ends). */
    fun withPlaying(events: List<TimelineEvent>, playing: NowPlaying?, today: LocalDate): List<TimelineEvent> {
        if (playing == null) return events
        val day = PartialDate.of(today)
        val index = events.indexOfFirst { it.date == day && it.item.recordKey == playing.instanceKey }
        if (index >= 0) return events.toMutableList().also { it[index] = it[index].copy(item = it[index].item.copy(playing = true)) }
        return events + TimelineEvent(day, TimelineItem(playing.instanceKey, playing.title, playing.artist, playing.coverPath, playing = true))
    }
}
