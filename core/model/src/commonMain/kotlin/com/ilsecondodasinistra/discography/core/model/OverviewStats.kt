package com.ilsecondodasinistra.discography.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** What the "Collezione" statistics need to know about one copy, beyond its [RecordSummary]. */
data class RecordFacts(
    val record: RecordSummary,
    /** Country of the pressing as Discogs words it ("Italy", "UK"); null when unknown. */
    val country: String?,
    val durationMs: Long,
    /** The duration is a guess (missing track times, filled from the average or the format). */
    val durationEstimated: Boolean,
    val trackCount: Int,
    val labels: List<String>,
    val artists: List<ArtistRef>,
    /** Release-level credits (producers, musicians, engineers…). */
    val credits: List<Credit> = emptyList(),
    /** What MusicBrainz says about each main artist, in the order of [artists]. */
    val artistInfos: List<ArtistInfo> = emptyList(),
    /** What Discogs' community says about the release (have, want, average rating). */
    val community: Community? = null,
    /** Weight of the copy in grams: Discogs' estimate, else a guess from the format ([WeightEstimate]); null = no idea. */
    val weightGrams: Int? = null,
)

/** Where an artist comes from and when it lived or played ("" / null = unknown). */
data class ArtistInfo(
    val country: String = "",
    /** MusicBrainz type: "Person", "Group", "Orchestra"… */
    val type: String? = null,
    val beginYear: Int? = null,
    val endYear: Int? = null,
    val ended: Boolean = false,
    /** "M", "F" or "O" (other) for a person; for a band only a hand-made verdict. Null = unknown. */
    val gender: String? = null,
    /** One character per member of a band, from MusicBrainz: M, F, O or `?` (not known). */
    val memberGenders: String = "",
) {
    /** "Group"/"Person" crossed with active/ended; "" when the type is unknown, "Other" for characters and the like. */
    val status: String
        get() = when (type) {
            null -> ""
            "Person" -> if (ended) "PersonEnded" else "PersonActive"
            "Group", "Orchestra", "Choir" -> if (ended) "GroupEnded" else "GroupActive"
            else -> "Other"
        }
}

/** What the credit roles Discogs uses say about a person's part. */
object CreditRoles {
    /** Technical, graphic and songwriting roles: not musicians. */
    val NON_MUSICIAN = listOf(
        "design", "artwork", "art by", "art direction", "photo", "cover", "layout", "lettering", "illustration",
        "graphic", "typograph", "sleeve", "liner notes", "notes", "master", "lacquer", "cut by", "engineer",
        "mixed", "recorded", "edited", "transfer", "restoration", "tape op", "management", "a&r", "coordinat",
        "copyright", "pressed", "manufactured", "distributed", "translated", "liaison", "legal", "booking",
        "executive", "compiled", "written", "lyrics", "words by", "composed", "songwriter",
    )

    fun isProducer(role: String): Boolean = role.contains("produc", ignoreCase = true) && !role.contains("executive", ignoreCase = true)

    fun isMusician(role: String): Boolean =
        !role.contains("produc", ignoreCase = true) && NON_MUSICIAN.none { role.contains(it, ignoreCase = true) }
}

/** The dimensions a chart of the collection can slice by. */
enum class OverviewDimension { Genre, Style, Decade, Country, Format, Label, YearAdded, Condition, Pressing, ArtistHours, Producer, AgeAtRelease, ArtistCountry, ArtistStatus, ArtistFormation, ArtistGender, ArtistNationality, Live }

/**
 * A slice of a chart. [key] is the raw category ("1970", "Italy", a [FormatCategory] name, "Original"…,
 * "" = unknown), [value] what the bar measures (copies, or hours for [OverviewDimension.ArtistHours]).
 * [artistId]: the Discogs artist behind a ranking of people (hours per artist, producers), 0 otherwise.
 */
data class OverviewGroup(
    val key: String,
    val value: Float,
    val records: List<RecordSummary>,
    val artistId: Long = 0,
    /** What the person did on those records, most frequent first (empty string = main artist); only in rankings of credited people. */
    val roles: List<String> = emptyList(),
)

data class OverviewKpis(
    val records: Int,
    val artists: Int,
    val labels: Int,
    val tracks: Int,
    val totalMs: Long,
    /** Copies whose duration is a guess. */
    val estimated: Int,
    val averageMs: Long,
    /** Years since the (original) release, averaged over the records with a year. */
    val averageAge: Float?,
    val medianAge: Int?,
)

/** What the copies of a decade are worth on Discogs ([withValue] of [records] have a price). */
data class DecadeValue(val decade: Int, val totalCents: Long, val withValue: Int, val records: List<RecordSummary>) {
    val averageCents: Long get() = if (withValue == 0) 0 else Math.round(totalCents.toDouble() / withValue)
}

data class DecadeValues(val rows: List<DecadeValue>, val withoutValue: Int)

/** A record that tops a ranking, with the number that earned it (minutes, tracks, a year). */
data class OverviewRecord(val record: RecordSummary, val value: Long)

data class OverviewRecords(
    val longest: OverviewRecord?,
    val shortest: OverviewRecord?,
    val oldest: OverviewRecord?,
    val newest: OverviewRecord?,
    val mostTracks: OverviewRecord?,
    val topArtist: Pair<ArtistRef, Int>?,
    val topDecade: Pair<Int, Int>?,
)

/** How much of the collection the listening log covers. */
data class ListeningCoverage(
    val listened: Int,
    val neverListened: List<RecordSummary>,
    /** Days needed to listen to everything once at the pace of the log; null without listens. */
    val daysToFinish: Int?,
)

/** In-memory statistics on the whole collection (pure: the screen only draws them). */
class OverviewStats(
    private val facts: List<RecordFacts>,
    private val listens: List<Listen>,
    private val today: LocalDate,
    private val zone: ZoneId = ZoneId.systemDefault(),
    /** Discogs value in euro cents by record key (copies without a price are missing). */
    private val values: Map<String, Int> = emptyMap(),
    private val birthYear: Int = DEFAULT_BIRTH_YEAR,
) {
    val isEmpty: Boolean get() = facts.isEmpty()

    /** The records in each rarity band, Very rare first; bands with no record are left out (key = [Rarity.name], value = copies). */
    fun rarity(mode: RarityMode): List<OverviewGroup> =
        facts.groupBy({ RarityScale.of(it.community, mode) }, { it.record })
            .map { (rarity, records) -> OverviewGroup(rarity.name, records.size.toFloat(), records) }
            .sortedBy { Rarity.valueOf(it.key).ordinal }

    /** Records added per year by genre (null with additions in a single year). */
    fun growth(): CollectionGrowth? = CollectionGrowth.of(facts.map { it.record })

    /** Estimated weight of the whole collection (copies without a figure are left out). */
    fun weight(): WeightEstimate.Total = WeightEstimate.total(facts)

    fun kpis(): OverviewKpis {
        val total = facts.sumOf { it.durationMs }
        val ages = facts.mapNotNull { f -> (f.record.originalYear ?: f.record.year)?.let { today.year - it } }
        return OverviewKpis(
            records = facts.size,
            artists = facts.flatMap { it.artists }.map { it.id }.filter { it > 0 }.toSet().size,
            labels = facts.flatMap { it.labels }.toSet().size,
            tracks = facts.sumOf { it.trackCount },
            totalMs = total,
            estimated = facts.count { it.durationEstimated },
            averageMs = if (facts.isEmpty()) 0 else total / facts.size,
            averageAge = ages.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
            medianAge = ages.sorted().takeIf { it.isNotEmpty() }?.let { it[it.size / 2] },
        )
    }

    fun records(): OverviewRecords {
        val timed = facts.filter { !it.durationEstimated }
        val originalYear = facts.mapNotNull { f -> f.record.originalYear?.let { f to it } }
        val topArtist = facts.flatMap { f -> f.artists.filter { it.id > 0 && !it.name.startsWith("Various") }.map { it to f.record.releaseId } }
            .groupBy({ it.first }, { it.second })
            .maxByOrNull { it.value.toSet().size }
            ?.let { it.key to it.value.toSet().size }
        val topDecade = facts.mapNotNull { it.record.decade }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.toPair()
        return OverviewRecords(
            longest = timed.maxByOrNull { it.durationMs }?.let { OverviewRecord(it.record, it.durationMs) },
            shortest = timed.minByOrNull { it.durationMs }?.let { OverviewRecord(it.record, it.durationMs) },
            oldest = originalYear.minByOrNull { it.second }?.let { OverviewRecord(it.first.record, it.second.toLong()) },
            newest = originalYear.maxByOrNull { it.second }?.let { OverviewRecord(it.first.record, it.second.toLong()) },
            mostTracks = facts.maxByOrNull { it.trackCount }?.takeIf { it.trackCount > 0 }?.let { OverviewRecord(it.record, it.trackCount.toLong()) },
            topArtist = topArtist,
            topDecade = topDecade,
        )
    }

    fun groups(dimension: OverviewDimension): List<OverviewGroup> = when (dimension) {
        OverviewDimension.Genre -> count { it.record.genres }
        OverviewDimension.Style -> count { it.record.styles }
        OverviewDimension.Label -> count { it.labels }
        OverviewDimension.Country -> count { listOf(it.country.orEmpty()) }
        OverviewDimension.Decade -> count { listOf(it.record.decade?.toString().orEmpty()) }.sortedByKey()
        OverviewDimension.YearAdded -> count { listOf(it.record.dateAdded.take(4).takeIf { y -> y.length == 4 && y.all(Char::isDigit) }.orEmpty()) }.sortedByKey()
        OverviewDimension.Format -> count { listOf(it.record.formatCategory.name) }
            .sortedBy { g -> FormatCategory.entries.indexOfFirst { it.name == g.key } }
        OverviewDimension.Condition -> count { listOf(MediaCondition.fromDiscogs(it.record.mediaCondition)?.name.orEmpty()) }
            .sortedBy { g -> MediaCondition.entries.indexOfFirst { it.name == g.key }.let { if (it < 0) Int.MAX_VALUE else it } }
        OverviewDimension.Pressing -> count { listOf(pressing(it.record)) }
        OverviewDimension.ArtistHours -> artistHours()
        OverviewDimension.Producer -> peopleGroups { f -> f.credits.filter { c -> CreditedPeople.roleParts(c.role).any(CreditRoles::isProducer) } }
        OverviewDimension.AgeAtRelease -> ageGroups()
        // Several main artists from different countries count the record in each; "" = nobody's country is known.
        OverviewDimension.ArtistCountry -> count { f -> f.artistInfos.map { it.country }.filter { it.isNotEmpty() }.ifEmpty { listOf("") } }
        OverviewDimension.ArtistStatus -> count { f -> f.artistInfos.map { it.status }.filter { it.isNotEmpty() }.ifEmpty { listOf("") } }
            .sortedBy { g -> ARTIST_STATUSES.indexOf(g.key).let { if (it < 0) Int.MAX_VALUE else it } }
        // Decade a person was born or a group formed in; the years of the oldest are kept apart (before 1900 are all "1800").
        OverviewDimension.ArtistFormation -> count { f ->
            f.artistInfos.mapNotNull { it.beginYear?.let { y -> (if (y < 1900) 1800 else y / 10 * 10).toString() } }.ifEmpty { listOf("") }
        }.sortedByKey()
        // One verdict per record: a mixed bill is decided by the half rule, not counted in each category.
        OverviewDimension.ArtistGender -> count { f -> listOf(genderKey(recordGenderVerdict(f.artistInfos))) }
            .sortedBy { g -> GENDER_KEYS.indexOf(g.key).let { if (it < 0) Int.MAX_VALUE else it } }
        // One verdict per record too (majority of its main artists), unlike ArtistCountry which counts a record in each country.
        OverviewDimension.ArtistNationality -> count { f -> listOf(nationalityKey(recordNationality(f.artistInfos.map { it.country }))) }
            .sortedBy { g -> NATIONALITY_KEYS.indexOf(g.key).let { if (it < 0) Int.MAX_VALUE else it } }
        // The record's own state (what the catalog says, or what a person decided): live, partly live, or a studio record ("None").
        OverviewDimension.Live -> count { f -> listOf(f.record.live.name) }
            .sortedBy { g -> LIVE_KEYS.indexOf(g.key).let { if (it < 0) Int.MAX_VALUE else it } }
    }

    private fun nationalityKey(nationality: Nationality): String = when (nationality) {
        Nationality.Italian -> "Italian"
        Nationality.Foreign -> "Foreign"
        Nationality.Mixed -> "Mixed"
        Nationality.Unknown -> ""
    }

    private fun genderKey(verdict: GenderVerdict): String = when (verdict) {
        GenderVerdict.Male -> "Male"
        GenderVerdict.Female -> "Female"
        GenderVerdict.Unknown -> ""
    }

    /** [people] (see [CreditedPeople]) ranked by the copies they are credited on, one count per copy. */
    fun credited(people: List<CreditedPerson>): List<OverviewGroup> {
        val copies = facts.groupBy({ it.record.releaseId }, { it.record })
        return people.mapNotNull { person ->
            val records = person.releaseIds.flatMap { copies[it].orEmpty() }
            if (records.isEmpty()) null else OverviewGroup(person.name, records.size.toFloat(), records, person.id, person.roles)
        }.sortedWith(compareByDescending<OverviewGroup> { it.value }.thenBy { it.key })
    }

    /** Credited people ranked by the records they appear on (names lose Discogs' " (2)" disambiguation). */
    private fun peopleGroups(credits: (RecordFacts) -> List<Credit>): List<OverviewGroup> {
        fun clean(name: String) = name.replace(DISCOGS_SUFFIX, "").trim()
        // The Discogs id behind each name (the most frequent one, should two people share it), for the artist page.
        val ids = facts.flatMap(credits).filter { it.artistId > 0 }.groupBy { clean(it.name) }
            .mapValues { (_, same) -> same.groupingBy { it.artistId }.eachCount().maxBy { it.value }.key }
        return count { f -> credits(f).map { clean(it.name) }.filter { it.isNotEmpty() && !it.startsWith("Various") } }
            .map { it.copy(artistId = ids[it.key] ?: 0) }
    }

    /** Records by the age you were at their (original) release: "-1" = before you were born. */
    private fun ageGroups(): List<OverviewGroup> =
        count { f -> listOf((f.record.originalYear ?: f.record.year)?.let { (it - birthYear).coerceAtLeast(-1).toString() }.orEmpty()) }
            .sortedWith(compareBy<OverviewGroup> { it.key.isEmpty() }.thenBy { it.key.toIntOrNull() ?: 0 })

    /** Discogs value of the copies by decade; copies without a price are only counted. */
    fun decadeValues(): DecadeValues {
        val byDecade = facts.mapNotNull { f -> f.record.decade?.let { it to f.record } }.groupBy({ it.first }, { it.second })
        val rows = byDecade.map { (decade, records) ->
            val priced = records.mapNotNull { values[it.key] }
            DecadeValue(decade, priced.sumOf { it.toLong() }, priced.size, records)
        }.sortedBy { it.decade }
        return DecadeValues(rows, facts.count { values[it.record.key] == null })
    }

    private fun pressing(record: RecordSummary): String {
        val year = record.year
        val original = record.originalYear
        return when {
            year == null || original == null -> ""
            year > original -> "Reissue"
            else -> "Original"
        }
    }

    private fun count(keys: (RecordFacts) -> List<String>): List<OverviewGroup> =
        facts.flatMap { f -> keys(f).distinct().map { it to f.record } }
            .groupBy({ it.first }, { it.second })
            .map { (key, records) -> OverviewGroup(key, records.size.toFloat(), records) }
            .sortedWith(compareByDescending<OverviewGroup> { it.value }.thenBy { it.key })

    /** Unknown ("") last. */
    private fun List<OverviewGroup>.sortedByKey() = sortedWith(compareBy<OverviewGroup> { it.key.isEmpty() }.thenBy { it.key })

    /** Hours of music per main artist (a record with several main artists counts in each). */
    private fun artistHours(): List<OverviewGroup> =
        facts.flatMap { f -> f.artists.filter { it.id > 0 && !it.name.startsWith("Various") }.map { it to f } }
            .groupBy({ it.first.id }, { it.first.name to it.second })
            .map { (id, rows) ->
                OverviewGroup(rows.first().first, rows.sumOf { it.second.durationMs } / HOUR_MS.toFloat(), rows.map { it.second.record }, artistId = id)
            }
            .sortedByDescending { it.value }

    fun coverage(): ListeningCoverage {
        val listenedIds = listens.map { it.releaseId }.toSet()
        val never = facts.map { it.record }.filter { it.releaseId !in listenedIds }
        val first = listens.minOfOrNull { it.startedAt }?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        val days = first?.let { (ChronoUnit.DAYS.between(it, today) + 1).coerceAtLeast(1) }
        val listenedMs = listens.sumOf { it.listenedMs }
        val daysToFinish = if (days != null && listenedMs > 0) {
            kotlin.math.ceil(kpis().totalMs.toDouble() / (listenedMs.toDouble() / days)).toInt()
        } else {
            null
        }
        return ListeningCoverage(
            listened = facts.count { it.record.releaseId in listenedIds },
            neverListened = never,
            daysToFinish = daysToFinish,
        )
    }

    companion object {
        const val HOUR_MS = 3_600_000L
        val ARTIST_STATUSES = listOf("GroupActive", "GroupEnded", "PersonActive", "PersonEnded", "Other")
        val GENDER_KEYS = listOf("Male", "Female", "")
        val NATIONALITY_KEYS = listOf("Italian", "Foreign", "Mixed", "")
        val LIVE_KEYS = listOf("Live", "Partial", "None")

        /** Key of the group that gathers the categories beyond the first ones in [compact]. */
        const val OTHERS_KEY = "~others"

        /** Categories shown before "Altri" in the pie and radar of a long ranking (a radar reads up to [RADAR_MAX] axes). */
        const val COMPACT_TOP = 7

        /**
         * The first [top] known groups of a ranking and one [OTHERS_KEY] group with all the rest (each record counted once),
         * then the unknown ("") one if any: a pie or a radar can't show dozens of countries.
         */
        fun compact(groups: List<OverviewGroup>, top: Int = COMPACT_TOP): List<OverviewGroup> {
            val known = groups.filter { it.key.isNotEmpty() }
            val rest = known.drop(top)
            val others = rest.flatMap { it.records }.distinctBy { it.key }
            return known.take(top) +
                listOfNotNull(if (rest.isEmpty()) null else OverviewGroup(OTHERS_KEY, others.size.toFloat(), others)) +
                groups.filter { it.key.isEmpty() }
        }

        /** Birth year before the user sets one in Settings (it drives the "records of when you were N" chart). */
        const val DEFAULT_BIRTH_YEAR = 1980

        /** A chart with this many bars (or fewer, but at least [RADAR_MIN]) can also be drawn as a radar. */
        const val RADAR_MIN = 3
        const val RADAR_MAX = 8

        fun radarCapable(bars: Int): Boolean = bars in RADAR_MIN..RADAR_MAX
    }
}

/** Discogs' " (2)" homonym suffix; compiled once, used for every credit of every record. */
private val DISCOGS_SUFFIX = Regex("""\s*\(\d+\)$""")
