package com.ilsecondodasinistra.discography.core.catalog

/**
 * The date of the FIRST release of a record (not of the pressing in the collection), as `YYYY`, `YYYY-MM` or `YYYY-MM-DD`.
 * Discogs masters only know the year, so the day and month come from MusicBrainz (first release date of the release group)
 * or from the `released` of the master's main release, and as a last resort from the pressing itself when it is from the first year.
 */
object OriginalRelease {
    /**
     * [originalYear] is the master's year (the year of the first release). A candidate counts only when its year is that one:
     * a main release from a later year is a reissue. MusicBrainz ([brainzDate]) wins, then the main release ([mainReleaseDate]),
     * then the collection's pressing ([ownReleased]); a more precise candidate that agrees with the winner on what the winner knows
     * (same year, same month) refines it. Without any valid candidate the result is [originalYear] alone.
     */
    fun resolve(originalYear: Int?, ownReleased: String?, brainzDate: String? = null, mainReleaseDate: String? = null): String? {
        val own = clean(ownReleased)
        val target = originalYear ?: own?.take(4)?.toIntOrNull() ?: clean(brainzDate)?.take(4)?.toIntOrNull() ?: return null
        val candidates = listOf(brainzDate, mainReleaseDate, ownReleased).mapNotNull(::clean).filter { it.take(4).toInt() == target }
        var best = candidates.firstOrNull() ?: return target.toString()
        for (other in candidates) {
            if (other.length > best.length && other.startsWith(best)) best = other
        }
        return best
    }

    /** `1976`, `1976-06` or `1976-06-12` from a Discogs/MusicBrainz date (`1976-06-00` = month only); null when there is no year. */
    fun clean(value: String?): String? {
        val parts = value?.trim()?.split("-") ?: return null
        val year = parts.getOrNull(0)?.takeIf { it.length == 4 }?.toIntOrNull()?.takeIf { it > 0 } ?: return null
        val month = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 } ?: return "%04d".format(year)
        val day = parts.getOrNull(2)?.toIntOrNull()?.takeIf { it in 1..31 } ?: return "%04d-%02d".format(year, month)
        return "%04d-%02d-%02d".format(year, month, day)
    }
}
