package com.ilsecondodasinistra.discography.core.catalog

import java.net.URLEncoder
import java.text.Normalizer
import kotlinx.serialization.json.JsonObject

/**
 * Where an artist comes from, read from a MusicBrainz artist search (pure: the importer and the app do the HTTP).
 * Discogs has no nationality; MusicBrainz knows `country` (ISO 3166-1 alpha-2) or at least the `area` of the artist.
 */
object MusicBrainz {
    /** The MusicBrainz artist picked for a Discogs name; [exactMatches] > 1 means the name is shared and the pick is a guess. */
    data class Match(
        val id: String,
        val name: String,
        val disambiguation: String?,
        val country: String?,
        val score: Int,
        val exactMatches: Int,
        /** "Person", "Group", "Orchestra", "Choir", "Character" or "Other". */
        val type: String?,
        /** Birth year of a person, formation year of a group. */
        val beginYear: Int?,
        /** Death or break-up year (only when [ended]; some artists are known to be over without a year). */
        val endYear: Int?,
        val ended: Boolean,
        /** "M", "F" or "O" (non-binary, other…) for a person; null when MusicBrainz doesn't say (or for groups). */
        val gender: String? = null,
    )

    /** Exact-name matches below this search score are not trusted. */
    const val MIN_SCORE = 85

    fun searchUrl(name: String): String {
        val query = URLEncoder.encode("artist:\"${name.replace("\"", "")}\"", "UTF-8")
        return "https://musicbrainz.org/ws/2/artist/?query=$query&fmt=json&limit=5"
    }

    /**
     * The best artist of a search [response] whose name equals [name] (case, accents and punctuation aside), preferring
     * the ones that know a country; null when nobody matches well enough.
     */
    fun pick(name: String, response: JsonObject): Match? {
        val wanted = normalize(name)
        if (wanted.isEmpty()) return null
        val exact = response.array("artists").mapNotNull { it.obj() }
            .filter { (it.int("score") ?: 0) >= MIN_SCORE && normalize(it.str("name").orEmpty()) == wanted }
        val best = exact.sortedWith(compareByDescending<JsonObject> { country(it) != null }.thenByDescending { it.int("score") ?: 0 }).firstOrNull() ?: return null
        return Match(
            id = best.str("id").orEmpty(),
            name = best.str("name").orEmpty(),
            disambiguation = best.str("disambiguation")?.takeIf { it.isNotBlank() },
            country = country(best),
            score = best.int("score") ?: 0,
            exactMatches = exact.size,
            type = best.str("type"),
            beginYear = year(best, "begin"),
            endYear = year(best, "end"),
            gender = genderCode(best.str("gender")),
            ended = (best["life-span"] as? JsonObject)?.get("ended")?.let { it is kotlinx.serialization.json.JsonPrimitive && it.content == "true" } ?: false,
        )
    }

    /** "male" → "M", "female" → "F", any other stated gender → "O", nothing or "not applicable" → null. */
    fun genderCode(gender: String?): String? = when (gender?.lowercase()) {
        null, "", "not applicable" -> null
        "male" -> "M"
        "female" -> "F"
        else -> "O"
    }

    /** Artist with its relations to other artists (members of a band, …). */
    fun lookupUrl(mbid: String): String = "https://musicbrainz.org/ws/2/artist/$mbid?inc=artist-rels&fmt=json"

    /** Ids of the people who were members of the band of a [lookupUrl] [response], in the order MusicBrainz lists them. */
    fun memberIds(response: JsonObject): List<String> =
        response.array("relations").mapNotNull { it.obj() }
            .filter { it.str("type") == "member of band" && it.str("direction") == "backward" }
            .mapNotNull { it.child("artist")?.str("id") }
            .distinct()

    /** Ids are searched together, this many per request. */
    const val IDS_PER_SEARCH = 40

    /** One search that returns the artists with these [ids] (their `gender` included). */
    fun searchByIdsUrl(ids: List<String>): String {
        val query = URLEncoder.encode("arid:(${ids.joinToString(" OR ")})", "UTF-8")
        return "https://musicbrainz.org/ws/2/artist/?query=$query&fmt=json&limit=100"
    }

    /** Gender code ([genderCode]) of each artist of a [searchByIdsUrl] [response] that states one. */
    fun genders(response: JsonObject): Map<String, String> =
        response.array("artists").mapNotNull { it.obj() }
            .mapNotNull { artist -> genderCode(artist.str("gender"))?.let { code -> artist.str("id")?.let { it to code } } }
            .toMap()

    /** One character per member in [ids] order: its gender code from [known], `?` when not known. */
    fun memberGenders(ids: List<String>, known: Map<String, String>): String = ids.joinToString("") { known[it] ?: "?" }

    /**
     * The release groups MusicBrainz links to a Discogs master (exact, no name matching): `relations[].release_group`
     * with its `first-release-date`. A 404 means the master isn't linked.
     */
    fun releaseGroupByMasterUrl(masterId: Long): String {
        val resource = URLEncoder.encode("https://www.discogs.com/master/$masterId", "UTF-8")
        return "https://musicbrainz.org/ws/2/url?resource=$resource&inc=release-group-rels&fmt=json"
    }

    /** First release date (`YYYY`, `YYYY-MM`, `YYYY-MM-DD`) of the release group of a [releaseGroupByMasterUrl] [response]; the earliest if several. */
    fun firstReleaseDate(response: JsonObject): String? =
        response.array("relations").mapNotNull { it.obj() }
            .mapNotNull { OriginalRelease.clean(it.child("release_group")?.str("first-release-date")) }
            .minOrNull()

    private fun year(artist: JsonObject, key: String): Int? =
        (artist["life-span"] as? JsonObject)?.str(key)?.take(4)?.toIntOrNull()

    /**
     * `country`, else the ISO code of the area, else of the begin area (where a band formed). A search gives no codes for
     * subdivisions, so the nations of the United Kingdom are known by name; other cities and regions stay unknown.
     */
    private fun country(artist: JsonObject): String? =
        artist.str("country")?.takeIf { it.length == 2 }?.uppercase()
            ?: listOf("area", "begin-area").firstNotNullOfOrNull { key ->
                val area = artist[key]?.obj() ?: return@firstNotNullOfOrNull null
                area.strings("iso-3166-1-codes").firstOrNull { it.length == 2 }?.uppercase() ?: UK_NATIONS[area.str("name")]
            }

    private val UK_NATIONS = mapOf("England" to "GB", "Scotland" to "GB", "Wales" to "GB", "Northern Ireland" to "GB")

    private fun normalize(text: String): String =
        // After NFD the accents are separate combining marks, which are not letters and so fall out here.
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).filter { it.isLetterOrDigit() }
}

/** The artist with what MusicBrainz says about it ([match] null = nothing known); [country] overrides the nationality; [checked] false = it could not be asked. */
fun ArtistDto.withOrigin(
    match: MusicBrainz.Match?,
    country: String? = match?.country,
    checked: Boolean = true,
    /** Genders of the members of a band ([MusicBrainz.memberGenders]); empty for a person or when not asked. */
    memberGenders: String = "",
): ArtistDto = copy(
    brainzChecked = checked,
    genderChecked = checked,
    gender = match?.gender,
    memberGenders = memberGenders,
    country = country,
    type = match?.type,
    beginYear = match?.beginYear,
    endYear = match?.endYear,
    ended = match?.ended ?: false,
)
