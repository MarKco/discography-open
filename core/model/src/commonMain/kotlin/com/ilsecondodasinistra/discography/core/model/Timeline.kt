package com.ilsecondodasinistra.discography.core.model

import java.time.temporal.ChronoUnit

/** One cover on a timeline. [count] > 1 = the same record several times in that column (listens in a day). */
data class TimelineItem(
    val recordKey: String,
    val title: String,
    val artist: String,
    /** Thumbnail path in the catalog; null = no image. */
    val thumbPath: String?,
    val count: Int = 1,
    /** Only on the purchases timeline: how the copy came in. */
    val kind: PurchaseKind? = null,
    /** The record on the turntable right now. */
    val playing: Boolean = false,
    val releaseId: Long = 0,
    /** Only on the listening timeline: every listen of that day was a half one. */
    val half: Boolean = false,
    /** Only on the listening timeline: the record left the collection (the log keeps just its release id): no cover, no title, nothing to open. */
    val removed: Boolean = false,
    /** Only on the listening timeline: it was heard in streaming (Last.fm), not on the turntable. */
    val streamed: Boolean = false,
)

/** Something that happened on [date] (a purchase "2016-03" is placed in the month, not on a day that was never written down). */
data class TimelineEvent(val date: PartialDate, val item: TimelineItem)

/** What the label above a column says: nothing, its month, or its year (also the first column and each new year). */
enum class TimelineMarker { None, Month, Year }

sealed interface TimelineEntry

/** All the items of [date] (a day, a month or a year, as precise as the data is), in the order they came. */
data class TimelineColumn(val date: PartialDate, val items: List<TimelineItem>, val marker: TimelineMarker) : TimelineEntry

/** A long time without anything: [days] between the end of the column before and the start of the one after. */
data class TimelineGap(val days: Long) : TimelineEntry {
    /** Whole months, rounded down (30.4 days). */
    val months: Int get() = (days / 30.4).toInt()
}

/** The timeline of a collection: columns oldest first with the gaps between them, plus what had no date. */
data class Timeline(val entries: List<TimelineEntry>, val undated: List<TimelineItem>) {
    val columns: List<TimelineColumn> get() = entries.filterIsInstance<TimelineColumn>()
    val isEmpty: Boolean get() = entries.isEmpty()
    val itemCount: Int get() = columns.sumOf { it.items.size }

    companion object {
        /**
         * [events] grouped by their date (a day, a month and a year stay separate columns: nothing is spread over the days it
         * could be), oldest first; a gap is added between two columns at least [minGapDays] apart. [undated] go apart.
         */
        fun build(events: List<TimelineEvent>, minGapDays: Int, undated: List<TimelineItem> = emptyList()): Timeline {
            val byDate = events.groupBy({ it.date }, { it.item })
            // Less precise first when they start on the same day: "2016" before "2016-01" before "2016-01-01".
            val dates = byDate.keys.sortedWith(compareBy<PartialDate> { it.start }.thenByDescending { it.end })
            val entries = ArrayList<TimelineEntry>()
            var previous: PartialDate? = null
            for (date in dates) {
                if (previous != null) {
                    val days = ChronoUnit.DAYS.between(previous.end, date.start)
                    if (days >= minGapDays) entries += TimelineGap(days)
                }
                entries += TimelineColumn(date, byDate.getValue(date), markerOf(previous, date))
                previous = date
            }
            return Timeline(entries, undated)
        }

        private fun markerOf(previous: PartialDate?, date: PartialDate): TimelineMarker = when {
            previous == null || previous.year != date.year -> TimelineMarker.Year
            date.month != null && date.month != previous.month -> TimelineMarker.Month
            else -> TimelineMarker.None
        }
    }
}
