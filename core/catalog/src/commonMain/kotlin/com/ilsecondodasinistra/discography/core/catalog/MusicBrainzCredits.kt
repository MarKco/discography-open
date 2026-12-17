package com.ilsecondodasinistra.discography.core.catalog

import java.net.URLEncoder
import java.util.UUID
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** One credit of a track as MusicBrainz says it, the role already written the Discogs way ("Guitar", "Composed By"). */
data class MbCredit(val mbid: String, val name: String, val role: String)

data class MbTrack(val number: String, val title: String, val credits: List<MbCredit>)

data class MbRelease(val id: String, val tracks: List<MbTrack>)

/** What asking for one MusicBrainz document gave: its text, "there is none" (404), or a failure worth trying again later. */
sealed interface MbFetch {
    data class Body(val text: String) : MbFetch
    data object Missing : MbFetch
    data object Failed : MbFetch
}

/** [Found] with the release to take the credits from (null: MusicBrainz has none for it), or [Unreachable]. */
sealed interface MbFind {
    data class Found(val release: MbRelease?) : MbFind
    data object Unreachable : MbFind
}

/**
 * Credits from MusicBrainz: the requests (exact links only: Discogs master → release group, or the Discogs release itself),
 * the parsing of a release with its recording and work relationships, and the role names. Pure; the files are the importer's.
 */
object MusicBrainzCredits {
    private const val BASE = "https://musicbrainz.org/ws/2"
    private const val INC = "recordings+artist-credits+artist-rels+recording-rels+work-rels+recording-level-rels+work-level-rels"

    /** The release group itself (its `primary-type` and `secondary-types`, e.g. "Live"). */
    fun releaseGroupUrl(groupId: String) = "$BASE/release-group/$groupId?fmt=json"

    /**
     * The secondary types ("Live", "Compilation"…) of a release group: a [releaseGroupUrl] response or a [releasesUrl] one (both carry
     * them at the top level). Null when the response has no such field at all (an answer from before MusicBrainz sent them).
     */
    fun secondaryTypes(response: JsonObject): List<String>? =
        (response["secondary-types"] as? kotlinx.serialization.json.JsonArray)?.mapNotNull { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }

    fun releasesUrl(groupId: String) = "$BASE/release-group/$groupId?inc=releases&fmt=json"

    fun releaseUrl(releaseId: String) = "$BASE/release/$releaseId?inc=$INC&fmt=json"

    /** The MusicBrainz release that links to this Discogs release, if any (a 404 = not linked). */
    fun releaseByDiscogsUrl(discogsReleaseId: Long): String {
        val resource = URLEncoder.encode("https://www.discogs.com/release/$discogsReleaseId", "UTF-8")
        return "$BASE/url?resource=$resource&inc=release-rels&fmt=json"
    }

    /** The release group of a [MusicBrainz.releaseGroupByMasterUrl] response. */
    fun groupId(response: JsonObject): String? =
        response.array("relations").mapNotNull { it.obj() }.firstNotNullOfOrNull { it.child("release_group")?.str("id") }

    /** The release of a [releaseByDiscogsUrl] response. */
    fun releaseId(response: JsonObject): String? =
        response.array("relations").mapNotNull { it.obj() }.firstNotNullOfOrNull { it.child("release")?.str("id") }

    /**
     * The releases of a release group worth asking about, best first: the same year as the pressing, the same country,
     * official; the earliest on a tie. Recordings are shared by the editions, so the first usually does.
     */
    fun candidates(group: JsonObject, year: Int?, country: String?, limit: Int = 3): List<String> {
        val iso = country?.let { COUNTRIES[it] }
        return group.array("releases").mapNotNull { it.obj() }.mapNotNull { r ->
            val id = r.str("id") ?: return@mapNotNull null
            val date = r.str("date").orEmpty()
            val score = (if (year != null && date.startsWith(year.toString())) 4 else 0) +
                (if (iso != null && r.str("country") == iso) 1 else 0) +
                (if (r.str("status") == "Official") 1 else 0)
            Triple(id, score, date.ifEmpty { "9999" })
        }.sortedWith(compareByDescending<Triple<String, Int, String>> { it.second }.thenBy { it.third }).take(limit).map { it.first }
    }

    /**
     * The MusicBrainz release to take the credits of a Discogs release from, asking through [fetch] (`key` names the document for a cache,
     * `url` is where it is): Discogs master → the release group linked to it → the best edition in it; for a release whose master isn't
     * linked, the MusicBrainz release linked to the Discogs release itself. Exact links only, no name matching. An edition with the wrong
     * number of tracks is skipped for the next candidate (up to three); [discogsTracks] is the number of tracks of the Discogs release.
     * Inline, so that [fetch] can suspend where the caller does (the app) or block (the importer).
     */
    inline fun find(masterId: Long?, discogsReleaseId: Long, year: Int?, country: String?, discogsTracks: Int, fetch: (key: String, url: String) -> MbFetch): MbFind {
        var groupId: String? = null
        if (masterId != null && masterId > 0) {
            val f = fetch("$masterId.rg", MusicBrainz.releaseGroupByMasterUrl(masterId))
            if (f is MbFetch.Failed) return MbFind.Unreachable
            groupId = json(f)?.let(::groupId)
        }
        val candidates: List<String>
        if (groupId != null) {
            val f = fetch("$groupId.releases", releasesUrl(groupId))
            if (f is MbFetch.Failed) return MbFind.Unreachable
            candidates = json(f)?.let { candidates(it, year?.takeIf { y -> y > 0 }, country) }.orEmpty()
        } else {
            val f = fetch("$discogsReleaseId.relurl", releaseByDiscogsUrl(discogsReleaseId))
            if (f is MbFetch.Failed) return MbFind.Unreachable
            candidates = listOfNotNull(json(f)?.let(::releaseId))
        }
        var first: MbRelease? = null
        for (candidate in candidates) {
            val f = fetch("$candidate.release", releaseUrl(candidate))
            if (f is MbFetch.Failed) return MbFind.Unreachable
            val mb = json(f)?.let(::parse) ?: continue
            if (first == null) first = mb
            if (mb.tracks.size == discogsTracks) return MbFind.Found(mb)
        }
        return MbFind.Found(first)
    }

    /** The document of a fetch as JSON; null when there is none or it can't be read. */
    fun json(fetch: MbFetch): JsonObject? =
        (fetch as? MbFetch.Body)?.let { runCatching { kotlinx.serialization.json.Json.parseToJsonElement(it.text).jsonObject }.getOrNull() }

    /** The release with the credits of each track (from the recording and from its works: composer, lyricist…). */
    fun parse(response: JsonObject): MbRelease? {
        val id = response.str("id") ?: return null
        val tracks = response.array("media").mapNotNull { it.obj() }.flatMap { m -> m.array("tracks").mapNotNull { it.obj() } }.map { t ->
            val recording = t.child("recording")
            MbTrack(t.str("number").orEmpty(), t.str("title") ?: recording?.str("title").orEmpty(), recording?.let(::credits).orEmpty())
        }
        return MbRelease(id, tracks)
    }

    private fun credits(recording: JsonObject): List<MbCredit> {
        val out = LinkedHashSet<MbCredit>()
        fun add(relation: JsonObject) {
            val artist = relation.child("artist") ?: return
            val name = artist.str("name") ?: return
            val mbid = artist.str("id") ?: return
            // "[traditional]", "[anonymous]"…: special entries, not people.
            if (name.startsWith("[")) return
            roles(relation.str("type").orEmpty(), relation.strings("attributes")).forEach { out += MbCredit(mbid, name, it) }
        }
        recording.array("relations").mapNotNull { it.obj() }.forEach { relation ->
            when (relation.str("target-type")) {
                "artist" -> add(relation)
                "work" -> relation.child("work")?.array("relations")?.mapNotNull { it.obj() }
                    ?.filter { it.str("target-type") == "artist" }?.forEach(::add)
            }
        }
        return out.toList()
    }

    private val MODIFIERS = setOf("guest", "additional", "solo", "co", "assistant", "associate", "executive")

    private val FAMILIES = mapOf("guitar family" to "Guitar", "membranophone" to "Percussion", "other instruments" to "Instruments")

    /** The Discogs-style roles of a MusicBrainz relationship of [type] with [attributes] ("instrument" + organ, piano → "Organ", "Piano"). */
    internal fun roles(type: String, attributes: List<String>): List<String> {
        val attrs = attributes.map { it.lowercase().trim() }
        val modifiers = attrs.filter { it in MODIFIERS }
        val rest = attrs.filter { it !in MODIFIERS }
        fun tag(role: String) = if (modifiers.isEmpty()) role else "$role [${modifiers.joinToString(", ") { it.title() }}]"
        return when (type) {
            "instrument" -> rest.map { instrument(it) }.distinct().ifEmpty { listOf("Instruments") }.map(::tag)
            "vocal" -> rest.map { vocal(it) }.distinct().ifEmpty { listOf("Vocals") }.map(::tag)
            "conductor" -> listOf(tag("Conductor"))
            "performing orchestra" -> listOf("Orchestra")
            "concertmaster" -> listOf("Concertmaster")
            "chorus master" -> listOf("Chorus Master")
            "composer" -> listOf("Composed By")
            "lyricist" -> listOf("Lyrics By")
            "writer" -> listOf("Written-By")
            "librettist" -> listOf("Libretto By")
            "arranger", "vocal arranger" -> listOf("Arranged By")
            "instrument arranger" -> listOf("Arranged By" + if (rest.isEmpty()) "" else " [${rest.joinToString(", ") { instrument(it) }}]")
            "orchestrator" -> listOf("Orchestrated By")
            "producer" -> listOf(
                when {
                    "executive" in modifiers -> "Executive-Producer"
                    "co" in modifiers -> "Co-Producer"
                    "assistant" in modifiers -> "Assistant Producer"
                    "additional" in modifiers -> "Producer [Additional]"
                    else -> "Producer"
                },
            )
            "engineer" -> rest.map { engineer(it) }.distinct().ifEmpty { listOf("Engineer") }
            "recording" -> listOf("Recorded By")
            "mix" -> listOf("Mixed By")
            "mastering" -> listOf("Mastered By")
            "sound" -> listOf("Sound Engineer")
            "audio" -> listOf("Audio Engineer")
            "balance" -> listOf("Balance Engineer")
            "editor" -> listOf("Edited By")
            "programming" -> listOf("Programmed By")
            "remixer" -> listOf("Remix")
            "photography" -> listOf("Photography By")
            "graphic design", "design/illustration" -> listOf("Design")
            "illustration" -> listOf("Illustration")
            "art direction" -> listOf("Art Direction")
            "translator" -> listOf("Translated By")
            "liner notes" -> listOf("Liner Notes")
            // Generic "misc" credits say what they are in the attributes; without them there is nothing to show.
            "misc" -> rest.map { it.title() }
            else -> listOf(type.title())
        }
    }

    private fun instrument(attribute: String): String {
        val clean = attribute.replace(Regex("""\s*\(.*?\)"""), "").trim()
        return FAMILIES[clean] ?: clean.title()
    }

    private fun vocal(attribute: String): String = when (attribute) {
        "lead vocals" -> "Lead Vocals"
        "background vocals" -> "Backing Vocals"
        "other vocals" -> "Vocals"
        else -> attribute.title()
    }

    private fun engineer(attribute: String): String = when (attribute) {
        "recording" -> "Recorded By"
        "mixing" -> "Mixed By"
        "mastering" -> "Mastered By"
        "sound" -> "Sound Engineer"
        "audio" -> "Audio Engineer"
        "balance" -> "Balance Engineer"
        "editing" -> "Edited By"
        else -> "Engineer"
    }

    private fun String.title(): String = split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

    /**
     * A stable id for a person MusicBrainz knows and Discogs doesn't (nobody to ask for an id): derived from the MBID, in a range
     * far above Discogs' ids, so it never collides and every `id > 0` rule of the app (rankings, artist page, separation) holds.
     */
    fun syntheticArtistId(mbid: String): Long {
        val uuid = UUID.fromString(mbid)
        return SYNTHETIC_BASE + ((uuid.mostSignificantBits xor uuid.leastSignificantBits) and 0x3FFF_FFFF_FFFFL)
    }

    const val SYNTHETIC_BASE = 1_000_000_000_000L

    /** Discogs spells the country of a release out; MusicBrainz uses ISO codes ("XE" = Europe, "XW" = worldwide). */
    private val COUNTRIES = mapOf(
        "Italy" to "IT", "UK" to "GB", "US" to "US", "Germany" to "DE", "France" to "FR", "Netherlands" to "NL", "Europe" to "XE",
        "Japan" to "JP", "Canada" to "CA", "Spain" to "ES", "Ireland" to "IE", "Sweden" to "SE", "Worldwide" to "XW", "Australia" to "AU",
        "Belgium" to "BE", "Switzerland" to "CH", "Austria" to "AT", "Portugal" to "PT", "Brazil" to "BR", "Greece" to "GR",
    )
}
