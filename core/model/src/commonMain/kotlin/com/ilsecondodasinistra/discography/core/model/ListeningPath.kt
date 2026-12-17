package com.ilsecondodasinistra.discography.core.model

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

/** Which links may join two records of a listening path. */
enum class PathScope {
    /** People, dates, songs and their writers. */
    Any,

    /** Any credited person (also design, mastering…). */
    People,

    /** Main artists, musicians and producers only. */
    Musicians,
}

/** Filters on the records a path may go through. */
data class PathFilter(
    val scope: PathScope = PathScope.Any,
    /** Empty = every nationality ([recordNationality]). */
    val nationalities: Set<Nationality> = emptySet(),
    /** Genres or styles: a record passes when it has at least one. Empty = all. */
    val genres: Set<String> = emptySet(),
    /** Skip records listened to in the last N days; 0 = only records never listened to; null = no filter. */
    val notListenedDays: Int? = null,
    /** A record passes when it has at least one of these moods. Empty = all. */
    val moods: Set<Mood> = emptySet(),
    /**
     * The radar's orbit around the record the path starts from, in thousandths: [ORBIT_FULL] = no limit; less keeps the path
     * among the records nearest to the first one ([PathRadar.insideCount]).
     */
    val orbit: Int = ORBIT_FULL,
) {
    companion object {
        const val ORBIT_FULL = 1000
    }
}

/** The kinds of closeness the radar tells apart (it gives each ship its colour): what a record mostly owes its closeness to the center to. */
enum class RadarSector { Players, Technicians, Songs, Time, Genre }

/** A record around the center: [closeness] is its score (higher = nearer), [rank] 0 = the nearest. */
data class RadarShip(val releaseId: Long, val sector: RadarSector, val closeness: Double, val rank: Int)

/** How close two records are and why: [parts] = what each kind of closeness adds, [reasons] = the links a path could follow between them. */
data class RadarLink(val total: Double, val parts: Map<RadarSector, Double>, val reasons: List<PathReason>)

/** The records that can be near [center] (those passing the filter, with something in common), nearest first. */
class PathRadar(val center: Long, val ships: List<RadarShip>, val orbit: Int) {
    /** How many of [ships] are inside the orbit. */
    val insideCount: Int get() = insideCount(ships.size, orbit)

    /** [closeness] of the ship as a share of the nearest one's, 0..1. */
    fun relative(ship: RadarShip): Double = ships.firstOrNull()?.closeness?.takeIf { it > 0.0 }?.let { (ship.closeness / it).coerceIn(0.0, 1.0) } ?: 0.0

    companion object {
        /** The orbit (thousandths) that holds about [count] of [total] records: the opposite of [insideCount]. */
        fun orbitFor(total: Int, count: Int): Int {
            if (total <= MIN_INSIDE || count >= total) return PathFilter.ORBIT_FULL
            if (count <= MIN_INSIDE) return 0
            return (ln(count.toDouble() / MIN_INSIDE) / ln(total.toDouble() / MIN_INSIDE) * PathFilter.ORBIT_FULL).toInt().coerceIn(0, PathFilter.ORBIT_FULL)
        }

        /** The smallest orbit: a path needs a few records to move through. */
        const val MIN_INSIDE = 12

        /** [total] records, orbit in thousandths: grows from [MIN_INSIDE] to all of them, on a logarithmic scale. */
        fun insideCount(total: Int, orbit: Int): Int {
            if (orbit >= PathFilter.ORBIT_FULL || total <= MIN_INSIDE) return total
            val t = orbit.coerceAtLeast(0) / PathFilter.ORBIT_FULL.toDouble()
            return kotlin.math.round(MIN_INSIDE * kotlin.math.exp(t * ln(total.toDouble() / MIN_INSIDE))).toInt().coerceIn(MIN_INSIDE, total)
        }
    }
}

/** Kinds of link, with how often the draw prefers each ([share]). */
enum class PathKind(val share: Double) {
    /** Musicians, producers and main artists in common (a band member and their solo record too). */
    Player(5.0),
    /** Technical, graphic and writing credits in common. */
    Technician(1.0),
    /** The same song, or the same person wrote one on each. */
    Song(2.5),
    Writer(2.0),
    /** Same month or day of release. */
    CloseDate(2.0),
    /** Same year of release only. */
    Year(1.0),
}

/** What joins two records of a path, with what it says. */
sealed interface PathReason {
    /** How much it counts when the next record is drawn. */
    val weight: Double

    /** What kind of link it is: the draw first picks a kind, then a record of that kind, so a kind with many records (the same year) doesn't drown the others. */
    val kind: PathKind

    /** [fromRoles] / [toRoles]: what the person did on each record (empty string = main artist). */
    data class Person(
        val personId: Long,
        val name: String,
        val fromRoles: List<String>,
        val toRoles: List<String>,
        val releaseCount: Int,
    ) : PathReason {
        private val musician = (fromRoles + toRoles).none { it.isNotEmpty() && !isPlayer(it) }
        override val kind: PathKind get() = if (musician) PathKind.Player else PathKind.Technician
        private val bothMain = fromRoles.contains("") && toRoles.contains("")
        override val weight: Double
            get() {
                val base = when {
                    bothMain -> 0.0
                    fromRoles.contains("") || toRoles.contains("") -> 3.0
                    musician -> 2.0
                    else -> 0.7
                }
                return base * 2.0 / (1.0 + ln(releaseCount.coerceAtLeast(1).toDouble()))
            }
    }

    /** Released the same day ([date] = "1975-09-12"), month ("1975-09") or year ("1975"). */
    data class SameDate(val date: String) : PathReason {
        override val weight: Double get() = when (date.length) { 10 -> 6.0; 7 -> 2.5; else -> 0.6 }
        override val kind: PathKind get() = if (date.length >= 7) PathKind.CloseDate else PathKind.Year
    }

    /** A song with the same title on both records. */
    data class SameSong(val title: String, val fromTitle: String, val toTitle: String) : PathReason {
        override val weight: Double get() = 3.0
        override val kind: PathKind get() = PathKind.Song
    }

    /** The same person wrote a song of each record. */
    data class SameWriter(val personId: Long, val name: String, val fromSong: String, val toSong: String) : PathReason {
        override val weight: Double get() = 2.5
        override val kind: PathKind get() = PathKind.Writer
    }


    companion object {
        internal fun isPlayer(role: String): Boolean =
            CreditedPeople.roleParts(role).any { CreditRoles.isProducer(it) || CreditRoles.isMusician(it) }
    }
}

/** A song of a release and who wrote it. */
data class PathSong(val releaseId: Long, val title: String, val writers: List<Pair<Long, String>> = emptyList())

/** The record drawn as the next one and why. */
data class PathStep(val releaseId: Long, val reasons: List<PathReason>)

/** Everything a path is drawn from. One [RecordSummary] per release. */
class PathData(
    records: List<RecordSummary>,
    links: List<SeparationLink>,
    songs: List<PathSong> = emptyList(),
    releaseCountries: Map<Long, List<String>> = emptyMap(),
    /** Epoch millis of the latest listen of each release; the listens change often, so the caller may replace it without rebuilding the rest. */
    @Volatile var lastListened: Map<Long, Long> = emptyMap(),
    /** Moods of each release (releases with none are missing); like [lastListened] it can be replaced at each call. */
    @Volatile var moods: Map<Long, List<Mood>> = emptyMap(),
) {
    val releases: List<RecordSummary> = records.distinctBy { it.releaseId }
    val byRelease: Map<Long, RecordSummary> = releases.associateBy { it.releaseId }

    internal val nationality: Map<Long, Nationality> =
        releases.associate { it.releaseId to recordNationality(releaseCountries[it.releaseId].orEmpty()) }

    private val valid = links.filter {
        it.releaseId in byRelease && it.personId > 0 && it.personId !in SeparationGraph.IGNORED && !it.name.startsWith("Various")
    }

    /** release → person → what they did (empty string = main artist). */
    internal val rolesOf: Map<Long, Map<Long, Set<String>>> = HashMap<Long, MutableMap<Long, MutableSet<String>>>().also { out ->
        valid.forEach { out.getOrPut(it.releaseId) { HashMap() }.getOrPut(it.personId) { linkedSetOf() } += if (it.isMain) "" else it.role }
    }
    internal val names: Map<Long, String> = HashMap<Long, String>().also { out -> valid.forEach { out.putIfAbsent(it.personId, it.name) } }
    internal val releasesOfPerson: Map<Long, Set<Long>> = HashMap<Long, MutableSet<Long>>().also { out ->
        valid.forEach { out.getOrPut(it.personId) { linkedSetOf() } += it.releaseId }
    }
    internal val mainArtists: Map<Long, Set<Long>> = HashMap<Long, MutableSet<Long>>().also { out ->
        valid.filter { it.isMain }.forEach { out.getOrPut(it.releaseId) { linkedSetOf() } += it.personId }
    }

    private fun dateOf(record: RecordSummary): PartialDate? =
        record.originalReleased?.let { PartialDate.parse(it) } ?: record.originalYear?.let { runCatching { PartialDate(it) }.getOrNull() }

    internal val dates: Map<Long, PartialDate> = releases.mapNotNull { r -> dateOf(r)?.let { r.releaseId to it } }.toMap()

    /** release → normalized title → the title as written. */
    internal val songsOf: Map<Long, Map<String, String>> = HashMap<Long, MutableMap<String, String>>().also { out ->
        songs.filter { it.releaseId in byRelease }.forEach { song ->
            val key = QuizData.normalizeTrack(song.title)
            if (key.length >= MIN_SONG_LETTERS && key !in GENERIC_TITLES) out.getOrPut(song.releaseId) { HashMap() }.putIfAbsent(key, song.title)
        }
    }
    internal val releasesOfSong: Map<String, Set<Long>> = HashMap<String, MutableSet<Long>>().also { out ->
        songsOf.forEach { (release, titles) -> titles.keys.forEach { out.getOrPut(it) { linkedSetOf() } += release } }
    }

    /** release → writer → the song (as written). */
    internal val writersOf: Map<Long, Map<Long, Pair<String, String>>> = HashMap<Long, MutableMap<Long, Pair<String, String>>>().also { out ->
        songs.filter { it.releaseId in byRelease }.forEach { song ->
            song.writers.forEach { (id, name) ->
                if (id > 0 && id !in SeparationGraph.IGNORED && !name.startsWith("Various")) out.getOrPut(song.releaseId) { HashMap() }.putIfAbsent(id, name to song.title)
            }
        }
    }
    internal val releasesOfWriter: Map<Long, Set<Long>> = HashMap<Long, MutableSet<Long>>().also { out ->
        writersOf.forEach { (release, writers) -> writers.keys.forEach { out.getOrPut(it) { linkedSetOf() } += release } }
    }

    internal companion object {
        const val MIN_SONG_LETTERS = 4
        val GENERIC_TITLES = setOf("intro", "outro", "untitled", "interlude", "prelude", "reprise", "overture", "finale", "instrumental")
    }
}

/**
 * Draws listening paths: from a record to a related one of another artist, as many steps as wanted. A step is a
 * weighted random pick among the records that share something with the last one (the people credited on both, the
 * date, a song or its writer, rare words), never the same main artist as the record before and never a record already
 * on the path. The path itself is just the list of release ids: the reasons are worked out again by [explain].
 */
class PathEngine(private val data: PathData) {
    /** Records that pass [filter]. */
    fun accepted(filter: PathFilter, now: Long = 0): List<RecordSummary> = data.releases.filter { passes(it, filter, now) }

    private fun passes(record: RecordSummary, filter: PathFilter, now: Long): Boolean {
        if (filter.nationalities.isNotEmpty() && data.nationality.getValue(record.releaseId) !in filter.nationalities) return false
        if (filter.genres.isNotEmpty() && (record.genres + record.styles).none { it in filter.genres }) return false
        if (filter.moods.isNotEmpty() && data.moods[record.releaseId].orEmpty().none { it in filter.moods }) return false
        val days = filter.notListenedDays
        if (days != null) {
            val last = data.lastListened[record.releaseId]
            if (days == 0 && last != null) return false
            if (days > 0 && last != null && now - last < days * DAY_MS) return false
        }
        return true
    }

    private class Scored(val sector: RadarSector, val total: Double)

    /** Closeness of every release to one center; only the last center is kept (the radar and the draw ask about the same one). */
    @Volatile private var scoreCache: Pair<Long, Map<Long, Scored>>? = null

    private fun scores(center: Long): Map<Long, Scored> {
        scoreCache?.takeIf { it.first == center }?.let { return it.second }
        val out = HashMap<Long, Scored>()
        for (other in data.releases) {
            val id = other.releaseId
            if (id == center) continue
            val parts = partsOf(center, id)
            val total = parts.sum()
            if (total <= 0.0) continue
            // A record near only by its year says little: it needs another kind of closeness to count as near.
            if (parts[RadarSector.Time.ordinal] == total && total < 1.0) continue
            out[id] = Scored(RadarSector.entries[parts.indices.maxBy { parts[it] }], total)
        }
        scoreCache = center to out
        return out
    }

    /** What each kind of closeness adds between two records, indexed by [RadarSector.ordinal]. */
    private fun partsOf(center: Long, id: Long): DoubleArray {
        val parts = DoubleArray(RadarSector.entries.size)
        for (reason in explain(center, id, PathScope.Any)) {
            when (reason.kind) {
                PathKind.Player -> parts[RadarSector.Players.ordinal] += reason.weight
                PathKind.Technician -> parts[RadarSector.Technicians.ordinal] += reason.weight * 0.6
                PathKind.Song, PathKind.Writer -> parts[RadarSector.Songs.ordinal] += reason.weight * 0.8
                PathKind.CloseDate, PathKind.Year -> Unit
            }
        }
        val a = data.dates[center]
        val b = data.dates[id]
        if (a != null && b != null) {
            parts[RadarSector.Time.ordinal] = 1.5 * exp(-abs(a.year - b.year) / 6.0)
            if (a.month != null && a.year == b.year && a.month == b.month) parts[RadarSector.Time.ordinal] += 1.5
        }
        val x = data.byRelease[center]?.let { tagWeights(it) }.orEmpty()
        val y = data.byRelease[id]?.let { tagWeights(it) }.orEmpty()
        if (x.isNotEmpty() && y.isNotEmpty()) {
            val shared = x.entries.sumOf { (k, w) -> if (k in y) minOf(w, y.getValue(k)) else 0.0 }
            val all = (x.keys + y.keys).sumOf { k -> maxOf(x[k] ?: 0.0, y[k] ?: 0.0) }
            if (all > 0) parts[RadarSector.Genre.ordinal] = 3.5 * shared / all
        }
        return parts
    }

    /** How close [to] is to [from] and what joins them (works for any two records, in the radar or not). */
    fun link(from: Long, to: Long): RadarLink {
        val parts = partsOf(from, to)
        return RadarLink(parts.sum(), RadarSector.entries.associateWith { parts[it.ordinal] }, explain(from, to, PathScope.Any).sortedByDescending { it.weight })
    }

    /** Genres weigh 1, styles 2 (a style says more). */
    private fun tagWeights(record: RecordSummary): Map<String, Double> =
        HashMap<String, Double>().also { m -> record.genres.forEach { m[it] = 1.0 }; record.styles.forEach { m[it] = 2.0 } }

    /** The radar around [center]: the records passing [filter] that have something in common with it, nearest first. */
    fun radar(center: Long, filter: PathFilter, now: Long = 0): PathRadar {
        val scores = scores(center)
        val ships = data.releases.mapNotNull { r ->
            val score = scores[r.releaseId] ?: return@mapNotNull null
            if (!passes(r, filter, now)) return@mapNotNull null
            Triple(r.releaseId, score.sector, score.total)
        }.sortedWith(compareByDescending<Triple<Long, RadarSector, Double>> { it.third }.thenBy { it.first })
            .mapIndexed { i, (id, sector, total) -> RadarShip(id, sector, total, i) }
        return PathRadar(center, ships, filter.orbit)
    }

    /** A random record that passes [filter], not in [avoid]; null when none does. */
    fun start(filter: PathFilter, random: Random, now: Long = 0, avoid: Set<Long> = emptySet()): Long? =
        accepted(filter, now).filter { it.releaseId !in avoid }.randomOrNull(random)?.releaseId

    /** The reasons [to] follows [from] within [scope]; empty when they have nothing in common. */
    fun explain(from: Long, to: Long, scope: PathScope = PathScope.Any): List<PathReason> {
        val reasons = ArrayList<PathReason>()
        val mine = data.rolesOf[from].orEmpty()
        val theirs = data.rolesOf[to].orEmpty()
        mine.keys.filter { it in theirs }.forEach { id ->
            val a = mine.getValue(id).toList()
            val b = theirs.getValue(id).toList()
            if (scope == PathScope.Musicians && !(a.any(::playsOrMain) && b.any(::playsOrMain))) return@forEach
            if (a.contains("") && b.contains("")) return@forEach
            reasons += PathReason.Person(id, data.names.getValue(id), a, b, data.releasesOfPerson.getValue(id).size)
        }
        if (scope == PathScope.Any) {
            val x = data.dates[from]
            val y = data.dates[to]
            if (x != null && y != null && x.year == y.year) {
                reasons += PathReason.SameDate(
                    when {
                        x.day != null && y.day != null && x.month == y.month && x.day == y.day -> x.toString()
                        x.month != null && y.month != null && x.month == y.month -> "%04d-%02d".format(x.year, x.month)
                        else -> "%04d".format(x.year)
                    },
                )
            }
            val songsA = data.songsOf[from].orEmpty()
            val songsB = data.songsOf[to].orEmpty()
            songsA.keys.filter { it in songsB }.take(3).forEach { reasons += PathReason.SameSong(songsA.getValue(it), songsA.getValue(it), songsB.getValue(it)) }
            val writersA = data.writersOf[from].orEmpty()
            val writersB = data.writersOf[to].orEmpty()
            writersA.keys.filter { it in writersB }.take(2).forEach { id ->
                val (name, songA) = writersA.getValue(id)
                reasons += PathReason.SameWriter(id, name, songA, writersB.getValue(id).second)
            }
        }
        return reasons
    }

    private fun playsOrMain(role: String) = role.isEmpty() || PathReason.isPlayer(role)

    /** Releases that share something with [from] within [scope] (not yet filtered). */
    private fun related(from: Long, scope: PathScope): Set<Long> {
        val out = linkedSetOf<Long>()
        data.rolesOf[from].orEmpty().keys.forEach { out += data.releasesOfPerson.getValue(it) }
        if (scope == PathScope.Any) {
            data.dates[from]?.let { d -> data.dates.forEach { (r, other) -> if (other.year == d.year) out += r } }
            data.songsOf[from].orEmpty().keys.forEach { out += data.releasesOfSong.getValue(it) }
            data.writersOf[from].orEmpty().keys.forEach { out += data.releasesOfWriter.getValue(it) }
        }
        out -= from
        return out
    }

    /**
     * The step after the last record of [path]. [rejected] are records the user turned down for this step. Null when
     * no record passing [filter] is related to the last one.
     */
    fun next(path: List<Long>, filter: PathFilter, random: Random, now: Long = 0, rejected: Set<Long> = emptySet()): PathStep? {
        val last = path.lastOrNull() ?: return null
        val lastMain = data.mainArtists[last].orEmpty()
        val recentMain = path.takeLast(RECENT).flatMap { data.mainArtists[it].orEmpty() }.toSet()
        val onPath = path.toSet()
        val options = ArrayList<Triple<PathStep, PathKind, Double>>()
        val orbit = if (filter.orbit < PathFilter.ORBIT_FULL) radar(path.first(), filter, now).let { r -> r.ships.take(r.insideCount).mapTo(HashSet()) { it.releaseId } + path.first() } else null
        for (candidate in related(last, filter.scope)) {
            if (candidate in onPath || candidate in rejected) continue
            if (orbit != null && candidate !in orbit) continue
            val record = data.byRelease[candidate] ?: continue
            if (!passes(record, filter, now)) continue
            val main = data.mainArtists[candidate].orEmpty()
            if (main.any { it in lastMain }) continue
            val reasons = explain(last, candidate, filter.scope)
            if (reasons.isEmpty()) continue
            var weight = reasons.sumOf { it.weight }
            if (weight <= 0.0) continue
            if (main.any { it in recentMain }) weight *= 0.15
            val sorted = reasons.sortedByDescending { it.weight }
            options += Triple(PathStep(candidate, sorted), sorted.first().kind, sqrt(weight))
        }
        if (options.isEmpty()) return null
        // First a kind of link (among those that have a record), then a record of that kind.
        val kinds = options.map { it.second }.distinct()
        var pickKind = random.nextDouble() * kinds.sumOf { it.share }
        val kind = kinds.firstOrNull { pickKind -= it.share; pickKind <= 0 } ?: kinds.last()
        val of = options.filter { it.second == kind }
        var pick = random.nextDouble() * of.sumOf { it.third }
        for ((step, _, weight) in of) {
            pick -= weight
            if (pick <= 0) return step
        }
        return of.last().first
    }

    /**
     * The choices of a "storia a bivi" after [path]: up to [count] different records, each with its reasons. The second is drawn
     * again a few times to be linked by another kind of link than the first, so the two roads really differ. [skip] = records already offered at this fork.
     */
    fun options(path: List<Long>, filter: PathFilter, random: Random, now: Long = 0, count: Int = 2, skip: Set<Long> = emptySet()): List<PathStep> {
        val out = ArrayList<PathStep>()
        while (out.size < count) {
            val rejected = out.mapTo(HashSet(skip)) { it.releaseId }
            var step = next(path, filter, random, now, rejected) ?: break
            if (out.isNotEmpty()) {
                val kinds = out.map { it.reasons.first().kind }.toSet()
                repeat(DIFFERENT_TRIES) {
                    if (step.reasons.first().kind !in kinds) return@repeat
                    next(path, filter, random, now, rejected)?.let { step = it }
                }
            }
            out += step
        }
        return out
    }

    /** [path] followed by up to [count] more records; shorter when the path runs out of records. */
    fun extend(path: List<Long>, count: Int, filter: PathFilter, random: Random, now: Long = 0): List<Long> {
        val out = path.toMutableList()
        repeat(count) { out += (next(out, filter, random, now)?.releaseId ?: return out) }
        return out
    }

    /**
     * "Cambia" on step [index]: the path up to it, then another record in its place (not the one it was, nor one
     * already tried) and [keep] more draws after. Null when no other record is related to the one before.
     */
    fun change(path: List<Long>, index: Int, filter: PathFilter, random: Random, now: Long = 0, tried: Set<Long> = emptySet(), keep: Int = 0): List<Long>? {
        if (index !in path.indices) return null
        val head = path.take(index)
        val replaced = path[index]
        val rejected = tried + replaced
        val step = if (head.isEmpty()) {
            start(filter, random, now, avoid = rejected)?.let { PathStep(it, emptyList()) }
        } else {
            next(head, filter, random, now, rejected)
        } ?: return null
        val kept = head + step.releaseId
        return if (keep > 0) extend(kept, keep, filter, random, now) else kept
    }

    private companion object {
        const val DIFFERENT_TRIES = 6
        const val DAY_MS = 86_400_000L
        const val RECENT = 6
    }
}
