package com.ilsecondodasinistra.discography.core.model

/** A person on a track and what they did there ([roles] without the list of tracks); the flags put the small "MB" / "OR" badges. */
data class TrackPerson(val artistId: Long, val name: String, val roles: List<String>, val fromMusicBrainz: Boolean, val fromMainRelease: Boolean = false)

/** Credits split in what people play or produce ([musicians]) and every other role (mixing, design, writing…). */
data class TrackCreditGroup(val musicians: List<TrackPerson>, val others: List<TrackPerson>) {
    val isEmpty: Boolean get() = musicians.isEmpty() && others.isEmpty()
}

/**
 * Who is credited on a track. [onTrack] is certain: the track's own credits and the release credits whose list of tracks includes it.
 * [wholeRecord] are the release credits without a (readable) list of tracks: Discogs means "the record", it doesn't say which tracks.
 */
data class TrackCredits(val onTrack: TrackCreditGroup, val wholeRecord: TrackCreditGroup) {
    val isEmpty: Boolean get() = onTrack.isEmpty && wholeRecord.isEmpty
}

fun Record.creditsOfTrack(index: Int): TrackCredits = creditsOfTrack(credits, tracklist, index)

/** The credits of the track at [index] of [tracklist]; headings and index tracks have none. */
fun creditsOfTrack(releaseCredits: List<Credit>, tracklist: List<Track>, index: Int): TrackCredits {
    val track = tracklist.getOrNull(index)?.takeIf { it.type == TrackType.Track }
    val none = TrackCreditGroup(emptyList(), emptyList())
    if (track == null) return TrackCredits(none, none)
    val positions = tracklist.filter { it.type == TrackType.Track && it.position.isNotBlank() }.map { it.position }
    val covering = mutableListOf<Credit>()
    val wholeRecord = mutableListOf<Credit>()
    releaseCredits.forEach { credit ->
        val spec = credit.tracks?.takeIf { it.isNotBlank() }
        val covered = spec?.let { trackPositionsOf(it, positions) }.orEmpty()
        when {
            covered.isEmpty() -> wholeRecord += credit
            track.position in covered -> covering += credit
        }
    }
    val onTrack = group(track.credits + covering, exclude = emptySet())
    // What a person already does on the track isn't repeated in the record-wide list.
    val seen = (track.credits + covering).flatMapTo(HashSet()) { c -> CreditedPeople.roleParts(c.role).map { personKey(c) to it.lowercase() } }
    return TrackCredits(onTrack, group(wholeRecord, exclude = seen))
}

private fun personKey(credit: Credit): String = if (credit.artistId > 0) "#${credit.artistId}" else credit.name

private fun group(credits: List<Credit>, exclude: Set<Pair<String, String>>): TrackCreditGroup {
    class Acc(val artistId: Long, val name: String) {
        val roles = LinkedHashSet<String>()
        var fromMusicBrainz = false
        var fromMainRelease = false
    }
    val musicians = LinkedHashMap<String, Acc>()
    val others = LinkedHashMap<String, Acc>()
    credits.forEach { credit ->
        val key = personKey(credit)
        CreditedPeople.roleParts(credit.role).forEach { part ->
            if ((key to part.lowercase()) in exclude) return@forEach
            // Producers count with the musicians, as in the rankings of credited people.
            val target = if (CreditRoles.isMusician(part) || CreditRoles.isProducer(part)) musicians else others
            val acc = target.getOrPut(key) { Acc(credit.artistId, credit.name) }
            acc.roles += part
            if (credit.fromMusicBrainz) acc.fromMusicBrainz = true
            if (credit.fromMainRelease) acc.fromMainRelease = true
        }
    }
    fun List<Acc>.people() = map { TrackPerson(it.artistId, it.name, it.roles.toList(), it.fromMusicBrainz, it.fromMainRelease) }
    return TrackCreditGroup(musicians.values.toList().people(), others.values.toList().people())
}

private val RANGE = Regex("""\s+to\s+|\s*[–—]\s*""", RegexOption.IGNORE_CASE)
private val HYPHEN = Regex("""\s*-\s*""")

/**
 * The positions of [positions] a list of tracks as Discogs writes it covers: "A1, A3", "A1 to A4", "1-3", "A1–A3, B2", a whole side ("A").
 * Parts that name no known track are ignored, so an unreadable list gives nothing.
 */
fun trackPositionsOf(spec: String, positions: List<String>): Set<String> {
    fun indexOfPosition(token: String): Int = positions.indexOfFirst { it.equals(token, ignoreCase = true) }

    /** A side ("A") is its first or last track. */
    fun sideEdge(token: String, last: Boolean): Int {
        if (token.isEmpty() || !token.all { it.isLetter() }) return -1
        val side = positions.indices.filter { positions[it].takeWhile { c -> c.isLetter() }.equals(token, ignoreCase = true) }
        return (if (last) side.lastOrNull() else side.firstOrNull()) ?: -1
    }

    fun edge(token: String, last: Boolean): Int = indexOfPosition(token).takeIf { it >= 0 } ?: sideEdge(token, last)

    val result = LinkedHashSet<String>()
    spec.split(',', ';', '&').map { it.trim() }.filter { it.isNotEmpty() }.forEach { part ->
        // A plain hyphen only splits when the whole part isn't a position itself ("1-1" is disc 1, track 1).
        val ends = if (indexOfPosition(part) >= 0) listOf(part) else part.split(RANGE).takeIf { it.size == 2 } ?: part.split(HYPHEN)
        val tokens = ends.map { it.trim() }.filter { it.isNotEmpty() }
        when (tokens.size) {
            1 -> {
                val first = edge(tokens[0], last = false)
                val last = edge(tokens[0], last = true)
                if (first >= 0) result += positions.subList(first, last + 1)
            }
            2 -> {
                val from = edge(tokens[0], last = false)
                val to = edge(tokens[1], last = true)
                if (from >= 0 && to >= from) result += positions.subList(from, to + 1)
                else listOf(from, to).filter { it >= 0 }.forEach { result += positions[it] }
            }
        }
    }
    return result
}
