package com.ilsecondodasinistra.discography.core.catalog

/**
 * For a record that is still poor in credits after MusicBrainz and the main release: the credits of the best OTHER edition of its Discogs master
 * (a CD, a reissue, the original of a different country), because Discogs credits are filled in edition by edition and one of them is often
 * far richer than the pressing owned (Acustica: 1 person on the LP, 16 on another edition of the master).
 *
 * One edition only, never a union: the one with the most credited people among those whose tracklist agrees with the pressing's (nearly the same
 * tracks, matched like [MainReleaseCredits]: position, then title, never by order). It is merged exactly like the main release: the owned pressing
 * (and MusicBrainz, and the main release) win, only what is missing is added, flagged [CreditDto.main] (badge "OR" = credit of another edition).
 * Merging twice adds nothing more, so the step is idempotent.
 */
object OtherEditionCredits {
    /** Records with at most this many credited people (release and track credits together) are looked at. */
    const val MAX_PEOPLE = 5

    class Edition(val releaseId: Long, val credits: List<CreditDto>, val tracklist: List<TrackDto>)

    private fun key(c: CreditDto) = if (c.artistId > 0) "#${c.artistId}" else "n:${CreditMerge.normalize(c.name)}"

    /** Distinct people credited anywhere in the record (the main artists don't count). */
    fun people(credits: List<CreditDto>, tracklist: List<TrackDto>): Int =
        (credits.asSequence() + tracklist.asSequence().flatMap { it.credits }).map(::key).toSet().size

    fun people(record: RecordDto) = people(record.credits, record.tracklist)

    private fun tracks(tracklist: List<TrackDto>) = tracklist.filter { it.type == "track" && it.position.isNotBlank() }

    /** Does the edition's tracklist agree with the record's: at least 80% of the larger one is matched. */
    private fun compatible(record: RecordDto, edition: Edition): Boolean {
        val own = tracks(record.tracklist).size
        val theirs = tracks(edition.tracklist)
        if (own == 0 || theirs.isEmpty()) return false
        val matched = CreditMerge.matchTracks(record, theirs.map { MbTrack(it.position, it.title, emptyList()) }, byOrder = false).size
        return matched * 5 >= maxOf(own, theirs.size) * 4
    }

    /** The edition to take from: compatible tracklist, most credited people, then the closest number of tracks, then the first listed. Null = none worth it. */
    fun best(record: RecordDto, editions: List<Edition>): Edition? {
        val own = tracks(record.tracklist).size
        val have = people(record)
        return editions.filter { it.releaseId != record.releaseId && compatible(record, it) }
            .map { it to people(it.credits, it.tracklist) }
            .filter { it.second > have }
            .sortedWith(compareByDescending<Pair<Edition, Int>> { it.second }.thenBy { Math.abs(tracks(it.first.tracklist).size - own) })
            .firstOrNull()?.first
    }

    fun merge(record: RecordDto, editions: List<Edition>): MainReleaseCredits.Result {
        if (people(record) > MAX_PEOPLE) return MainReleaseCredits.Result(record, 0)
        val edition = best(record, editions) ?: return MainReleaseCredits.Result(record, 0)
        return MainReleaseCredits.merge(record, edition.credits, edition.tracklist, once = false)
    }
}
