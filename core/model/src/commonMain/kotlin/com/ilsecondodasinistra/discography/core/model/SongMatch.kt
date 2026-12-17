package com.ilsecondodasinistra.discography.core.model

/** A track of the collection that a recognised song probably is. */
data class SongMatch(
    val record: RecordSummary,
    /** The title the record gives to the track. */
    val trackTitle: String,
    /** The title is the same once case, accents, punctuation and bracketed notes are ignored (otherwise only after cutting " - …" and " / …"). */
    val exactTitle: Boolean,
    /** The album the service named is the record's title. */
    val sameAlbum: Boolean,
    /** The artist agrees (or the album does). False = only the title is the same: the user is asked, nothing starts by itself. */
    val artistAgrees: Boolean = true,
)

/** What to do with the matches of a recognised song. */
sealed interface SongDecision {
    /** No record of the collection has the song. */
    data object NotInCollection : SongDecision

    /** One release is clearly the one: put it on. */
    data class Single(val match: SongMatch) : SongDecision

    /** Several releases are as likely (a live record, a compilation, a reissue…): ask, best first, one per release. */
    data class Choose(val matches: List<SongMatch>) : SongDecision
}

/**
 * Which records of the collection hold a song a recognition service found (title, artist, maybe album). Pure.
 * The title and the artist decide, or the title and the album when the artist differs (soundtracks, compilations); a title alone gives a weak match ([SongMatch.artistAgrees] = false); the album also puts the likelier records first, because the same song is often on a live record, a compilation and its own album.
 */
object SongMatcher {
    fun find(title: String, artist: String, album: String?, records: List<RecordSummary>): List<SongMatch> {
        val wanted = QuizData.normalizeTrack(title)
        val wantedLoose = looseKeys(title)
        if (wanted.isEmpty() && wantedLoose.isEmpty()) return emptyList()
        val artistParts = artistParts(artist)
        val albumKey = album?.let(QuizData::normalizeTrack).orEmpty()
        return records.mapNotNull { record ->
            val sameAlbum = albumKey.isNotEmpty() && QuizData.normalizeTrack(record.title) == albumKey
            val track = record.trackTitles.firstOrNull { wanted.isNotEmpty() && QuizData.normalizeTrack(it) == wanted }
            val exact = track != null
            val found = track ?: record.trackTitles.firstOrNull { sharesLooseKey(wantedLoose, it) } ?: return@mapNotNull null
            // The album settles it when the artist differs: a soundtrack is credited to its cast by Shazam and to its composer on Discogs, a compilation to "Various".
            val artistOk = sameAlbum || sameArtist(artistParts, record.artist)
            when {
                artistOk -> SongMatch(record, found, exact, sameAlbum)
                // Only the title is the same (another artist's song of that name, a cover, a credit written differently): worth asking, never worth guessing.
                exact && wanted.length >= MIN_WEAK_TITLE -> SongMatch(record, found, exactTitle = true, sameAlbum = false, artistAgrees = false)
                else -> null
            }
        }.sortedWith(compareByDescending<SongMatch> { it.artistAgrees }.thenByDescending { it.exactTitle }.thenByDescending { it.sameAlbum })
    }

    /**
     * One match per release (copies of a release share the song; the first copy stands for them), then: a single release = [SongDecision.Single]; several, and the best
     * is the only one with the same album, or the only one whose track title is exact = [SongDecision.Single]; otherwise [SongDecision.Choose].
     * [preferredReleaseId] is the record the user is looking at when they ask (the detail page): when the choice would be asked and that record is among the
     * matches (even a weak one), it is the answer, because whoever listens with a record's page open most likely means that record.
     */
    fun decide(matches: List<SongMatch>, preferredReleaseId: Long? = null): SongDecision {
        val decision = decide(matches)
        if (decision is SongDecision.Choose && preferredReleaseId != null) {
            matches.firstOrNull { it.record.releaseId == preferredReleaseId }?.let { return SongDecision.Single(it) }
        }
        return decision
    }

    private fun decide(matches: List<SongMatch>): SongDecision {
        val all = matches.distinctBy { it.record.releaseId }
        if (all.isEmpty()) return SongDecision.NotInCollection
        // Matches whose artist agrees come first and are enough; with only title matches the user says whether it is the record.
        val perRelease = all.filter { it.artistAgrees }
        if (perRelease.isEmpty()) return SongDecision.Choose(all.take(MAX_CHOICES))
        if (perRelease.size == 1) return SongDecision.Single(perRelease[0])
        val best = perRelease[0]
        val sameAlbum = perRelease.filter { it.sameAlbum }
        if (best.sameAlbum && sameAlbum.size == 1) return SongDecision.Single(best)
        val exact = perRelease.filter { it.exactTitle && (it.sameAlbum || sameAlbum.isEmpty()) }
        if (exact.size == 1 && sameAlbum.size <= 1) return SongDecision.Single(exact[0])
        return SongDecision.Choose(perRelease.take(MAX_CHOICES))
    }

    const val MAX_CHOICES = 6

    /** A title shorter than this ("Intro", "Sì") is too common to suggest a record by itself. */
    const val MIN_WEAK_TITLE = 4

    /** The first track of [tracks] (a record's own list) that [title] names, as [find] reads titles; null when none does. */
    fun trackOf(title: String, tracks: List<Track>): Track? {
        val wanted = QuizData.normalizeTrack(title)
        val loose = looseKeys(title)
        val real = tracks.filter { it.type == TrackType.Track }
        return real.firstOrNull { wanted.isNotEmpty() && QuizData.normalizeTrack(it.title) == wanted }
            ?: real.firstOrNull { sharesLooseKey(loose, it.title) }
    }

    /**
     * What a title may be called besides its exact name, each part normalized: without a leading track number ("1. ", "02 - "), without a trailing "Pt. 1" / "Part Two",
     * and each side of "A / B" (a medley) or "A - B" (a subtitle) on its own. Parts shorter than [MIN_WEAK_TITLE] are too common to tell songs apart and are left out.
     */
    private fun looseKeys(title: String): Set<String> {
        val bare = title.replace(LEADING_NUMBER, "")
        return bare.split(PART_SEPARATORS).map { part ->
            QuizData.normalizeTrack(part.replace(TRAILING_PART, ""))
        }.filter { it.length >= MIN_WEAK_TITLE }.toSet()
    }

    private fun sharesLooseKey(wanted: Set<String>, trackTitle: String): Boolean = wanted.isNotEmpty() && looseKeys(trackTitle).any { it in wanted }

    /** A credit "A & B feat. C" as the people it names, each normalized and without a leading "The". */
    internal fun artistParts(artist: String): List<String> =
        artist.split(SEPARATORS).map(::artistKey).filter { it.isNotEmpty() }

    private fun artistKey(name: String): String = QuizData.normalizeTrack(name).removePrefix("the ")

    internal fun sameArtist(wanted: List<String>, recordArtist: String): Boolean {
        val own = artistParts(recordArtist) + artistKey(recordArtist)
        return wanted.any { w -> own.any { it == w } } || wanted.size > 1 && wanted.joinToString(" ") in own
    }

    private val LEADING_NUMBER = Regex("""^\s*\d{1,2}\s*[.)\-–]\s+""")
    private val TRAILING_PART = Regex("""[,\s]*\b(?:pts?\.?|parts?|parte)\s*[\divxIVX,&\-–\s]+$""", RegexOption.IGNORE_CASE)
    private val PART_SEPARATORS = Regex("""\s+[-–/]\s+""")

    private val SEPARATORS = Regex("""\s*(?:,|&|\band\b|\be\b|\bfeat\.?|\bfeaturing\b|\bft\.?|\bwith\b|\bcon\b|/|\+)\s*""", RegexOption.IGNORE_CASE)
}
