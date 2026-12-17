package com.ilsecondodasinistra.discography.core.data.listening

import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.Record
import com.ilsecondodasinistra.discography.core.model.Track
import com.ilsecondodasinistra.discography.core.model.TrackType
import com.ilsecondodasinistra.discography.core.model.TurntableMedia

/** Playing time of a record, possibly estimated when Discogs has no (or partial) durations. */
data class RecordDuration(val totalMs: Long, val firstTrackMs: Long, val estimated: Boolean) {

    companion object {
        private const val MINUTE = 60_000L

        /** Only the vinyl counts: tracks of a bundled CD or DVD are left out ([TurntableMedia]). */
        fun of(record: Record): RecordDuration = estimate(
            TurntableMedia.tracks(record.tracklist, record.formats.map { it.name }),
            record.summary.formatCategory,
            record.summary.discCount,
        )

        /**
         * Sums the track durations. An index track with its own duration stands for its sub
         * tracks (which follow it and usually have no duration). Missing durations are filled
         * with the average of the known ones; with no durations at all the total comes from
         * the format (an LP side pair ≈ 40'), and the first track is total / track count.
         */
        fun estimate(tracks: List<Track>, category: FormatCategory, discCount: Int): RecordDuration {
            val units = playableUnits(tracks)
            val known = units.mapNotNull { it }
            if (known.isEmpty()) {
                val total = formatDefault(category, discCount)
                // The real track count when known (a 7" with 2 tracks: 4' each), else a typical LP's.
                return RecordDuration(total, total / (units.size.takeIf { it > 0 } ?: DEFAULT_TRACKS), estimated = true)
            }
            val average = known.sum() / known.size
            val total = units.sumOf { it ?: average }
            return RecordDuration(total, units.first() ?: average, estimated = known.size < units.size)
        }

        /** One duration (or null when unknown) per playable unit, in order. */
        private fun playableUnits(tracks: List<Track>): List<Long?> {
            val units = mutableListOf<Long?>()
            var skippingSubTracks = false
            for (track in tracks) {
                when (track.type) {
                    TrackType.Heading -> skippingSubTracks = false
                    TrackType.Index -> {
                        val duration = parse(track.duration)
                        skippingSubTracks = duration != null
                        if (duration != null) units += duration
                    }
                    TrackType.Track -> {
                        if (skippingSubTracks && isSubPosition(track.position)) continue
                        skippingSubTracks = false
                        units += parse(track.duration)
                    }
                }
            }
            return units
        }

        /** "B1-i", "B1.a", "B1a", "" are positions of sub tracks of an index track. */
        private fun isSubPosition(position: String): Boolean =
            position.isEmpty() || '-' in position || '.' in position || position.last().isLowerCase()

        private fun formatDefault(category: FormatCategory, discCount: Int): Long = MINUTE * when (category) {
            FormatCategory.SevenInch -> 8L * discCount.coerceAtLeast(1)
            FormatCategory.TenInch -> 25L * discCount.coerceAtLeast(1)
            FormatCategory.SingleLp -> 40L
            FormatCategory.DoubleLp -> 80L
            FormatCategory.MultiLp -> 40L * discCount.coerceAtLeast(3)
            // A box can hold a single LP (plus CDs and DVDs, which don't count).
            FormatCategory.BoxSet -> 40L * discCount.coerceAtLeast(1)
            FormatCategory.Other -> 45L * discCount.coerceAtLeast(1)
        }

        private const val DEFAULT_TRACKS = 8

        /** Parses "m:ss" or "h:mm:ss"; null when blank or malformed. */
        fun parse(duration: String?): Long? {
            val parts = duration?.trim()?.takeIf { it.isNotEmpty() }?.split(":") ?: return null
            if (parts.size !in 2..3) return null
            val numbers = parts.map { it.toLongOrNull() ?: return null }
            val seconds = numbers.fold(0L) { acc, n -> acc * 60 + n }
            return (seconds * 1000).takeIf { it > 0 }
        }
    }
}

/** Value of a listening session: full (≥ half the record), half (> first track) or nothing. */
object ListenWeight {
    const val FULL = 1f
    const val HALF = 0.5f

    fun of(listenedMs: Long, duration: RecordDuration): Float? = when {
        listenedMs * 2 >= duration.totalMs -> FULL
        listenedMs > duration.firstTrackMs -> HALF
        else -> null
    }
}
