package com.ilsecondodasinistra.discography.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

/** A recorded listening session of a release (all copies of a release share the history). */
data class Listen(
    val id: Long,
    val releaseId: Long,
    val instanceKey: String,
    /** Epoch millis. */
    val startedAt: Long,
    val endedAt: Long,
    val listenedMs: Long,
    val durationMs: Long,
    /** 1 = full listen, 0.5 = half listen. */
    val weight: Float,
    val manual: Boolean,
    /** Put on by "Riconosci il disco": the record was identified by listening to it. */
    val recognized: Boolean = false,
    /** Streaming (Last.fm), not the turntable: it only exists while the statistics include Last.fm and is never saved. */
    val streamed: Boolean = false,
)

/** The record currently on the turntable. Times are epoch millis. */
data class NowPlaying(
    val releaseId: Long,
    val instanceKey: String,
    val title: String,
    val artist: String,
    val coverPath: String?,
    val startedAt: Long,
    val durationMs: Long,
    val firstTrackMs: Long,
    /**
     * The tracks the session goes through, with the pauses between sides. Known for a record put on by "Riconosci", and for one put on by hand when all its tracks have
     * a time: there they only tell when a side ends, more or less ([recognized] false: no track is said to be playing). Empty = unknown.
     */
    val side: List<SideTrack> = emptyList(),
    /** Put on by "Riconosci il disco": the listen it becomes is marked as recognised. */
    val recognized: Boolean = false,
) {
    val endsAt: Long get() = startedAt + durationMs

    /**
     * The track of [side] playing at [now]; null when the position is not known (only "Riconosci" knows it), the session has not started, it is over, or the
     * record is being turned over (the time between two sides or discs, see [changeAt]).
     */
    fun trackAt(now: Long): SideTrack? {
        if (!recognized) return null
        val elapsed = now - startedAt
        return side.lastOrNull { elapsed >= it.startMs }?.takeIf { elapsed < it.startMs + it.durationMs }
    }

    /** What the record really played up to [now]: the elapsed time without the pauses of a change of side or disc (all of it when the sides are not known). */
    fun activeAt(now: Long): Long {
        val elapsed = (now - startedAt).coerceIn(0, durationMs)
        if (side.isEmpty()) return elapsed
        return side.sumOf { (minOf(elapsed, it.startMs + it.durationMs) - it.startMs).coerceIn(0, it.durationMs) }
    }

    /** The length of the session without the pauses of a change of side or disc. */
    val activeDurationMs: Long get() = if (side.isEmpty()) durationMs else side.sumOf { it.durationMs }.coerceAtMost(durationMs)

    /** Index in [side] of the track that follows the change of side or disc going on at [now] (the record is being turned over); null when there is none. */
    fun changeIndexAt(now: Long): Int? {
        val elapsed = now - startedAt
        for (i in 1 until side.size) {
            val previousEnd = side[i - 1].startMs + side[i - 1].durationMs
            if (side[i].startMs > previousEnd && elapsed >= previousEnd && elapsed < side[i].startMs) return i
        }
        return null
    }

    /** The change of side or disc going on at [now], with the time the player has left before the next track starts by itself. */
    fun changeAt(now: Long): TurntableChange? = changeIndexAt(now)?.let { i ->
        TurntableChange(
            disc = isDiscChange(i),
            next = side[i],
            remainingMs = side[i].startMs - (now - startedAt),
        )
    }

    /** When the change of side or disc before track [index] begins; null when that track follows the previous one without a pause. */
    fun changeStart(index: Int): Long? {
        val previous = side.getOrNull(index - 1) ?: return null
        val next = side.getOrNull(index) ?: return null
        val end = previous.startMs + previous.durationMs
        return if (next.startMs > end) startedAt + end else null
    }

    /** When the next change of side or disc begins, strictly after [now]; null when there is none left. */
    fun nextChangeStart(now: Long): Long? = side.indices.firstNotNullOfOrNull { i -> changeStart(i)?.takeIf { it > now } }

    /** The latest change begun at most [withinMs] ago, still going on or not: index in [side] of the track after it. */
    fun recentChangeIndex(now: Long, withinMs: Long): Int? =
        side.indices.lastOrNull { i -> changeStart(i)?.let { it <= now } == true }?.takeIf { i -> changeStart(i)?.let { now - it <= withinMs } == true }

    /** Whether the change before track [index] is one of disc and not of side. */
    fun isDiscChange(index: Int): Boolean =
        index in 1 until side.size && positionDisc(side[index - 1].position) != positionDisc(side[index].position)

    /**
     * The session once track [index] (the first of its side) starts at [now] and not when it was planned: it and what follows move. Null when [now] is before that
     * change, or when the next change has begun already (too late to say anything about this one).
     */
    fun sideStartedAt(index: Int, now: Long): NowPlaying? {
        val begin = changeStart(index) ?: return null
        val following = (index + 1 until side.size).firstNotNullOfOrNull { changeStart(it) } ?: endsAt
        if (now < begin || now >= following) return null
        val delta = (now - startedAt) - side[index].startMs
        return copy(
            side = side.mapIndexed { i, track -> if (i >= index) track.copy(startMs = track.startMs + delta) else track },
            durationMs = durationMs + delta,
        )
    }

    fun progress(now: Long): Float = ((now - startedAt).toFloat() / durationMs).coerceIn(0f, 1f)

    fun remainingMs(now: Long): Long = (endsAt - now).coerceAtLeast(0)
}

/** A change of side ([disc] false) or of disc going on: [remainingMs] before the [next] track starts by itself. */
data class TurntableChange(val disc: Boolean, val next: SideTrack, val remainingMs: Long)

/** How long turning a record over takes before the next side starts by itself, and changing a disc for the next one of an album. */
const val SIDE_CHANGE_MS = 30_000L
const val DISC_CHANGE_MS = 60_000L

/**
 * The disc a track position belongs to: sides "A" and "B" are the first disc, "C" and "D" the second…; "2-3" (disc 2, track 3) names it. A
 * record without sides ("1", "2") is one disc.
 */
fun positionDisc(position: String): Int {
    val letters = position.replace(Regex("^LP-?", RegexOption.IGNORE_CASE), "").takeWhile { it.isLetter() }
    if (letters.isNotEmpty()) return (letters.first().uppercaseChar() - 'A') / 2
    return if ('-' in position) position.substringBefore('-').toIntOrNull() ?: 0 else 0
}

/** A track of the side on the platter; [startMs] counts from the start of the session. */
data class SideTrack(val position: String, val title: String, val startMs: Long, val durationMs: Long) {
    companion object {
        private const val FIELD = '\u001f'
        private const val ROW = '\u001e'

        /** Plain text for the preferences file; titles never hold the two control characters used as separators. */
        fun encode(tracks: List<SideTrack>): String =
            tracks.joinToString(ROW.toString()) { listOf(it.position, it.title, it.startMs, it.durationMs).joinToString(FIELD.toString()) { f -> f.toString().filter { c -> c != FIELD && c != ROW } } }

        fun decode(text: String?): List<SideTrack> {
            if (text.isNullOrEmpty()) return emptyList()
            return text.split(ROW).mapNotNull { row ->
                val p = row.split(FIELD)
                if (p.size != 4) return@mapNotNull null
                SideTrack(p[0], p[1], p[2].toLongOrNull() ?: return@mapNotNull null, p[3].toLongOrNull() ?: return@mapNotNull null)
            }
        }
    }
}

/** Listens of one month; [value] sums weights (a half listen counts 0.5). */
data class MonthValue(val month: YearMonth, val value: Float)

/** Sum of weights: 1 per full listen, 0.5 per half listen. */
fun List<Listen>.totalWeight(): Float = sumOf { it.weight.toDouble() }.toFloat()

/** When the listen started, in [zone]. */
fun Listen.startTime(zone: ZoneId): ZonedDateTime = Instant.ofEpochMilli(startedAt).atZone(zone)

fun Listen.month(zone: ZoneId): YearMonth = YearMonth.from(startTime(zone))

/** One value per month from the first listen to [today]'s month, empty months included. */
fun List<Listen>.monthlySeries(zone: ZoneId, today: LocalDate): List<MonthValue> {
    if (isEmpty()) return emptyList()
    val byMonth = groupBy { it.month(zone) }.mapValues { (_, listens) -> listens.totalWeight() }
    val last = maxOf(YearMonth.from(today), byMonth.keys.max())
    return generateSequence(byMonth.keys.min()) { it.plusMonths(1) }
        .takeWhile { it <= last }
        .map { MonthValue(it, byMonth[it] ?: 0f) }
        .toList()
}

/** Enough data for a per-record chart: at least 3 listens over at least 2 different months. */
fun List<Listen>.chartWorthy(zone: ZoneId): Boolean = size >= 3 && map { it.month(zone) }.distinct().size >= 2
