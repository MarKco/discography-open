package com.ilsecondodasinistra.discography.core.model

import java.text.Normalizer
import kotlin.random.Random
import java.time.ZoneId

/**
 * What the questions are made from, indexed once: the releases of the collection (one copy each), who is credited on them and
 * what they play. Built from the records and the same [SeparationLink]s the degrees of separation use.
 */
class QuizData(
    val copies: List<RecordSummary>,
    private val links: List<SeparationLink>,
    facts: List<RecordFacts> = emptyList(),
    bandMembers: Map<Long, ArtistMembers> = emptyMap(),
    /** Every listen of the log. */
    val listens: List<Listen> = emptyList(),
    /** What each copy cost and is worth, by copy key. */
    val money: Map<String, CopyMoney> = emptyMap(),
    val zone: ZoneId = ZoneId.systemDefault(),
    /** The year the user was born, when known (settings). */
    val birthYear: Int? = null,
    /** The lyrics of the tracks that have some (bundled with the catalog). */
    lyrics: List<QuizLyrics> = emptyList(),
    /** The countries of the main artists of each release (MusicBrainz, "" = unknown), for the origin of the lyric questions. */
    releaseCountries: Map<Long, List<String>> = emptyMap(),
) {
    /** One copy of each release, to ask about. */
    val releases: List<RecordSummary> = copies.distinctBy { it.releaseId }
    val byRelease: Map<Long, RecordSummary> = releases.associateBy { it.releaseId }

    /** Every copy by key. */
    internal val copyByKey: Map<String, RecordSummary> = copies.associateBy { it.key }

    /** Weight of the listens of each release (a full listen is 1, half 0.5), for the releases still in the collection. */
    internal val listenWeight: Map<Long, Float> =
        listens.filter { it.releaseId in byRelease }.groupBy { it.releaseId }.mapValues { (_, l) -> l.sumOf { it.weight.toDouble() }.toFloat() }

    /** People ↔ records of the collection, musicians and producers only, for the degrees of separation. */
    internal val separation: SeparationGraph by lazy { SeparationGraph(links.filter { it.releaseId in byRelease }, onlyMusicians = true) }

    /** The day of the latest listen of each release. */
    internal val lastListen: Map<Long, java.time.LocalDate> by lazy {
        listens.filter { it.releaseId in byRelease }.groupBy { it.releaseId }
            .mapValues { (_, l) -> java.time.Instant.ofEpochMilli(l.maxOf { it.startedAt }).atZone(zone).toLocalDate() }
    }

    /** Tracks with lyrics of the releases of the collection. */
    internal val lyricTracks: List<QuizLyrics> = lyrics.filter { it.releaseId in byRelease && it.lines.size >= MIN_LYRIC_LINES }

    /** Nationality of each release by its main artists' countries. */
    private val releaseNationality: Map<Long, Nationality> = releaseCountries.mapValues { recordNationality(it.value) }

    /** Whether the lyric questions may be about [releaseId] when only [origins] are asked (artists of unknown nationality only when both are). */
    internal fun isLyricsOriginAsked(releaseId: Long, origins: Set<LyricsOrigin>): Boolean =
        (releaseNationality[releaseId] ?: Nationality.Unknown).isAskedWith(origins)

    /** Normalized line → how many tracks of the collection have it (lines too short to be told apart are not counted). */
    private val lineOwners: Map<String, Int> by lazy {
        val owners = HashMap<String, Int>()
        lyricTracks.forEach { t -> lineOwnersOf(t).forEach { owners.merge(it, 1, Int::plus) } }
        owners
    }

    /** The distinct normalized lines of [track] that can identify a song. */
    internal fun lineOwnersOf(track: QuizLyrics): Set<String> =
        track.lines.map(::normalizeLyric).filter { it.length >= MIN_VERSE_LINE }.toSet()

    /** Two consecutive lines of [track] that no other track of the collection has: a verse that names the song. Null when the track has none. */
    internal fun verseOf(track: QuizLyrics, random: Random): List<String>? {
        val normalized = track.lines.map(::normalizeLyric)
        val at = (0 until track.lines.size - 1).filter { i ->
            normalized[i].length >= MIN_VERSE_LINE && normalized[i + 1].length >= MIN_VERSE_LINE &&
                normalized[i] != normalized[i + 1] && lineOwners[normalized[i]] == 1 && lineOwners[normalized[i + 1]] == 1
        }
        if (at.isEmpty()) return null
        val i = at.random(random)
        return listOf(track.lines[i].trim(), track.lines[i + 1].trim())
    }

    /** One row of facts (duration, labels, pressing country, community) per release. */
    internal val factsByRelease: Map<Long, RecordFacts> = facts.filter { it.record.releaseId in byRelease }.associateBy { it.record.releaseId }

    /** Country of each main artist of [record] ("" = MusicBrainz doesn't say); empty when the record has no artist data. */
    internal fun countriesOf(record: RecordSummary): List<String> = factsByRelease[record.releaseId]?.artistInfos?.map { it.country }.orEmpty()

    /** What MusicBrainz says about an artist, with a release of theirs to show. */
    internal class ArtistEntry(val id: Long, val name: String, val info: ArtistInfo, val release: Long)

    /** Main artists of the releases, by Discogs id. Filled after [names]. */
    internal val artistEntries = LinkedHashMap<Long, ArtistEntry>()

    /** Bands of the collection with at least three members listed. */
    internal val bands: Map<Long, ArtistMembers> = bandMembers.filterValues { it.members.size >= 3 }

    /** Name of everyone with a Discogs id. */
    internal val names = HashMap<Long, String>()

    /** Releases where a person appears in any way. */
    internal val releasesOf = HashMap<Long, MutableSet<Long>>()

    /** Main artists of a release. */
    internal val mainArtists = HashMap<Long, MutableList<Pair<Long, String>>>()

    /** person → release → every role they have there besides being a main artist, as Discogs words it ("Guitar", "Producer"…). */
    internal val credits = HashMap<Long, HashMap<Long, LinkedHashSet<String>>>()

    /** Release → the people credited as producers on it. */
    internal val producersOf = HashMap<Long, MutableSet<Long>>()

    /** Release → everyone credited on it in any way (main artists too). */
    internal val peopleOf = HashMap<Long, MutableSet<Long>>()

    /** Releases where the person is a main artist. */
    internal val mainReleases = HashMap<Long, MutableSet<Long>>()

    /** person → release → instruments they play there (lower case → as Discogs words it). */
    internal val instruments = HashMap<Long, HashMap<Long, LinkedHashMap<String, String>>>()

    /** Releases where the person plays something without being a main artist of it. */
    internal val playerReleases = HashMap<Long, MutableSet<Long>>()

    /** Release → people who play something on it without being a main artist of it. */
    internal val playersOf = HashMap<Long, MutableSet<Long>>()

    /** Releases where the person is credited with an instrument, main artist or not. */
    internal val instrumentReleases = HashMap<Long, MutableSet<Long>>()

    /** Every instrument a person plays on any record of the collection (lower case). */
    internal val personInstruments = HashMap<Long, MutableSet<String>>()

    /** The most credited instruments, as Discogs words them: where wrong answers come from. */
    internal val instrumentPool: List<String>

    init {
        links.forEach { link ->
            if (link.releaseId !in byRelease || link.personId <= 0 || link.personId in IGNORED || link.name.startsWith("Various")) return@forEach
            names.putIfAbsent(link.personId, link.name)
            releasesOf.getOrPut(link.personId) { linkedSetOf() } += link.releaseId
            peopleOf.getOrPut(link.releaseId) { linkedSetOf() } += link.personId
            if (link.isMain) {
                mainReleases.getOrPut(link.personId) { linkedSetOf() } += link.releaseId
                val list = mainArtists.getOrPut(link.releaseId) { mutableListOf() }
                if (list.none { it.first == link.personId }) list += link.personId to link.name
            } else {
                if (CreditedPeople.roleParts(link.role).any { CreditRoles.isProducer(it) }) producersOf.getOrPut(link.releaseId) { linkedSetOf() } += link.personId
                CreditedPeople.roleParts(link.role).map(CreditedPeople::baseRole).filter { it.isNotBlank() }.forEach { role ->
                    credits.getOrPut(link.personId) { HashMap() }.getOrPut(link.releaseId) { linkedSetOf() } += role
                }
                CreditedPeople.roleParts(link.role).mapNotNull(QuizInstruments::of).forEach { instrument ->
                    instruments.getOrPut(link.personId) { HashMap() }.getOrPut(link.releaseId) { linkedMapOf() }.putIfAbsent(instrument.lowercase(), instrument)
                }
            }
        }
        instruments.forEach { (person, byRelease) ->
            byRelease.forEach { (release, played) ->
                instrumentReleases.getOrPut(person) { linkedSetOf() } += release
                personInstruments.getOrPut(person) { linkedSetOf() } += played.keys
            }
        }
        // A main artist's own instrument credits count for "what does X play", not for "who played on both".
        instruments.forEach { (person, byRelease) ->
            byRelease.keys.filter { it !in mainReleases[person].orEmpty() }.forEach { release ->
                playerReleases.getOrPut(person) { linkedSetOf() } += release
                playersOf.getOrPut(release) { linkedSetOf() } += person
            }
        }
        factsByRelease.values.forEach { f ->
            f.artists.forEachIndexed { i, a ->
                val info = f.artistInfos.getOrNull(i) ?: return@forEachIndexed
                if (a.id > 0 && a.id !in IGNORED && !a.name.startsWith("Various")) artistEntries.putIfAbsent(a.id, ArtistEntry(a.id, names[a.id] ?: a.name, info, f.record.releaseId))
            }
        }
        val counts = HashMap<String, Int>()
        val display = HashMap<String, String>()
        instruments.values.forEach { byRelease -> byRelease.values.forEach { played -> played.forEach { (lower, shown) -> counts.merge(lower, 1, Int::plus); display.putIfAbsent(lower, shown) } } }
        instrumentPool = counts.entries.sortedByDescending { it.value }.take(POOL_SIZE).map { display.getValue(it.key) }
    }

    /** Normalized track title → releases that have it (copies count once). */
    internal val trackOwners: Map<String, Set<Long>> by lazy {
        val owners = HashMap<String, MutableSet<Long>>()
        releases.forEach { r -> r.trackTitles.forEach { t -> normalizeTrack(t).takeIf { it.isNotEmpty() }?.let { owners.getOrPut(it) { linkedSetOf() } += r.releaseId } } }
        owners
    }

    /** Tracks that only this release has in the collection, titles as printed. */
    internal fun uniqueTracks(release: RecordSummary): List<String> {
        val album = normalizeTrack(release.title)
        return release.trackTitles.distinctBy(::normalizeTrack).filter { title ->
            val n = normalizeTrack(title)
            n.length >= MIN_TRACK_TITLE && n != album && trackOwners[n] == setOf(release.releaseId)
        }
    }

    /** First release date as far as it is known; null when the record has no usable date. */
    internal fun dateOf(record: RecordSummary): PartialDate? =
        (record.originalReleased ?: (record.originalYear ?: record.year)?.toString())?.let(PartialDate::parse)

    /** Releases with a first release date, with that date. */
    internal val dated: List<Pair<RecordSummary, PartialDate>> by lazy { releases.mapNotNull { r -> dateOf(r)?.let { r to it } } }

    internal companion object {
        /** Various (194), Unknown Artist (355). */
        val IGNORED = setOf(194L, 355L)
        const val POOL_SIZE = 40
        const val MIN_TRACK_TITLE = 4
        const val MIN_LYRIC_LINES = 8
        const val MIN_VERSE_LINE = 14

        /** A track title without case, accents, punctuation and "(Remastered)"-like notes: what two releases must share to count as the same song. */
        fun normalizeTrack(title: String): String = FastNormalizer.normalize(title)

    }
}

/** Which Discogs roles are something a person plays or sings, as opposed to technical, graphic and writing credits. */
internal object QuizInstruments {
    private val KEYWORDS = listOf(
        "guitar", "bass", "drum", "percussion", "piano", "keyboard", "organ", "synth", "sax", "flute", "violin", "viola", "cello", "trumpet",
        "trombone", "clarinet", "oboe", "harmonica", "accordion", "banjo", "mandolin", "harp", "vocal", "voice", "conga", "bongo", "tambourine",
        "mellotron", "harpsichord", "bassoon", "horn", "tuba", "sitar", "strings", "fiddle", "ukulele", "vibraphone", "marimba", "timpani",
        "cornet", "flugelhorn", "recorder", "bouzouki", "glockenspiel", "clavinet", "moog", "rhodes", "wurlitzer", "cymbal", "maracas", "shaker",
        "bells", "theremin", "lute", "dulcimer", "whistle", "bandoneon", "kazoo",
    )

    /** "Guitar Technician" and the like match a keyword but are not played. "recorded" and not "record": a recorder is an instrument. */
    private val EXCLUDED = listOf(
        "tech", "arrang", "orchestrat", "conduct", "direct", "engineer", "recorded", "mix", "master", "produc", "design", "cover", "photo",
        "written", "lyric", "compos", "transcri", "edit", "transfer", "assist", "coordinat", "copyist", "contractor", "leader", "management",
        "performer", "choir", "ensemble",
    )

    /** The instrument or voice of one role part ("Vocals [Lead]" → "Vocals"), null when it is not one. */
    fun of(rolePart: String): String? {
        val role = CreditedPeople.baseRole(rolePart).trim()
        if (role.isEmpty()) return null
        val lower = role.lowercase()
        if (KEYWORDS.none { lower.contains(it) } || EXCLUDED.any { lower.contains(it) }) return null
        return role
    }

    /** Voice credits ("Vocals", "Backing Vocals", "Voice"): too easy to guess for a singer, "What does X play" questions leave them out. */
    fun isVoice(instrument: String): Boolean = instrument.lowercase().let { "vocal" in it || "voice" in it }

    /** The words of an instrument, to tell that "Acoustic Guitar" and "Bass Guitar" are related. */
    fun tokens(instrument: String): Set<String> = instrument.lowercase().split(Regex("""[^a-z]+""")).filter { it.length > 2 }.toSet()
}

/** The lyrics of one track as the quiz needs them: where it is and its lines as printed. */
data class QuizLyrics(val releaseId: Long, val position: String, val title: String, val lines: List<String>)
