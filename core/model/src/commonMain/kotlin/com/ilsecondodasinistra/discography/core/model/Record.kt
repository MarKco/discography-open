package com.ilsecondodasinistra.discography.core.model

/** Lightweight row used by the collection list, search and sorting. */
data class RecordSummary(
    val key: String,
    val releaseId: Long,
    val title: String,
    val artist: String,
    val year: Int?,
    val originalYear: Int?,
    val label: String,
    val catalogNumber: String,
    val formatDisplay: String,
    val formatCategory: FormatCategory,
    val discCount: Int,
    val rating: Int?,
    val folder: String,
    val genres: List<String>,
    val styles: List<String>,
    val dateAdded: String,
    /** Discogs release date: "1976", "1976-06-00" or "1976-06-12". */
    val released: String? = null,
    /** Date of the FIRST release ("1976", "1976-06", "1976-06-12"; no zero parts); [released] is that of the pressing owned. */
    val originalReleased: String? = null,
    val cover: RecordImage?,
    /** Normalized haystack: artist, title, label, catalog number, track titles, credited people. */
    val searchText: String,
    val trackTitles: List<String> = emptyList(),
    val creditNames: List<String> = emptyList(),
    /** Condition of the vinyl as Discogs words it ("Very Good Plus (VG+)"); null when not graded. */
    val mediaCondition: String? = null,
    /** Live recording: what the catalog says, or what a person corrected it to (see [LiveState]). */
    val live: LiveState = LiveState.None,
) {
    val decade: Int? get() = (originalYear ?: year)?.let { it / 10 * 10 }
}

data class Record(
    val summary: RecordSummary,
    val masterId: Long?,
    val artists: List<ArtistCredit>,
    val released: String?,
    val country: String?,
    val labels: List<LabelCredit>,
    val formats: List<Format>,
    val tracklist: List<Track>,
    val credits: List<Credit>,
    val companies: List<Company>,
    val identifiers: List<Identifier>,
    val images: List<RecordImage>,
    val releaseNotes: String?,
    val community: Community?,
    val mediaCondition: String?,
    val sleeveCondition: String?,
    val collectionNotes: String?,
    /** The artists as printed on the cover, when the list shows the main names instead ("Battiato" → "Franco Battiato"). */
    val coverArtist: String = "",
    /** Discogs' estimate of the weight of the release in grams (sleeve included); null = not known. */
    val estimatedWeight: Int? = null,
)

/** Image path relative to the bundled catalog assets folder. */
data class RecordImage(
    val path: String,
    val thumbPath: String,
    val width: Int,
    val height: Int,
) {
    val aspectRatio: Float get() = if (height > 0) width.toFloat() / height else 1f
}

data class ArtistCredit(val artistId: Long, val name: String, val join: String?)

data class LabelCredit(val name: String, val catalogNumber: String?)

data class Format(val name: String, val quantity: Int, val descriptions: List<String>, val text: String?)

data class Track(
    val position: String,
    val type: TrackType,
    val title: String,
    val duration: String?,
    val artists: List<ArtistCredit>,
    val credits: List<Credit>,
)

enum class TrackType { Track, Heading, Index }

/**
 * [fromMusicBrainz]: the credit was added from MusicBrainz (Discogs has no such credit, or says less about what the person plays).
 * [fromMainRelease]: it comes from the main release of the master (usually the original edition), the owned pressing lacking it.
 */
data class Credit(
    val artistId: Long,
    val name: String,
    val role: String,
    val tracks: String?,
    val fromMusicBrainz: Boolean = false,
    val fromMainRelease: Boolean = false,
)

data class Company(val name: String, val role: String, val catalogNumber: String?)

data class Identifier(val type: String, val value: String, val description: String?)

data class Community(val rating: Double?, val ratingCount: Int?, val have: Int?, val want: Int?)
