package com.ilsecondodasinistra.discography.core.catalog

/** "A, B & C": names with the Discogs `join` that follows each one (`,` or a word such as `&`, `And`). */
fun joinArtistCredits(parts: List<Pair<String, String?>>): String = buildString {
    parts.forEach { (name, join) ->
        append(name)
        join?.let { append(if (it == ",") ", " else " $it ") }
    }
}.trim()

/**
 * Discogs lists the same artist with the name printed on the cover (`anv`: "Battiato", "F. Battiato"):
 * the app shows the main name (`ArtistCreditDto.name`: "Franco Battiato") so one artist is one name.
 * Exception: when an id is credited more than once (Discogs repeats an alias for each person) the cover
 * names are the real information and stay.
 */
private val RecordDto.repeatsAnArtist: Boolean get() = artists.map { it.artistId }.toSet().size != artists.size

/** Name of the main artist [credit] as the app shows it. */
fun RecordDto.shownName(credit: ArtistCreditDto): String =
    if (repeatsAnArtist) credit.anv ?: credit.name else credit.name

/** The main artists of the record with their main names, joined like on the cover. */
fun RecordDto.canonicalArtists(): String =
    if (artists.isEmpty() || repeatsAnArtist) artistsDisplay else joinArtistCredits(artists.map { shownName(it) to it.join })
