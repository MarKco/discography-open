package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.CreditedPeople
import java.text.Normalizer

/**
 * Puts the credits of a MusicBrainz release into a [RecordDto]. Discogs wins on a duplicate; MusicBrainz adds what is missing
 * and, for what a person plays, replaces Discogs when it is more detailed (more instruments, or the tracks they are on when
 * Discogs doesn't say). The credits it adds sit on the tracks and carry [CreditDto.mb].
 */
object CreditMerge {
    class Result(val record: RecordDto, val added: Int, val replaced: Int, val matchedTracks: Int)

    internal enum class Category { Performance, Writing, Arrangement, Production, Engineering, Other }

    private val WRITING = listOf("written", "compos", "lyric", "words", "music by", "songwriter", "libretto", "text by")
    private val ARRANGEMENT = listOf("arrang", "orchestrat")
    private val ENGINEERING = listOf("engineer", "mix", "record", "master", "programm", "sound", "edit", "transfer", "lacquer", "cut by")
    private val OTHER = listOf("design", "photo", "artwork", "cover", "layout", "illustrat", "art direction", "graphic", "sleeve", "liner", "translat", "creative")

    internal fun category(role: String): Category {
        val r = CreditedPeople.baseRole(role).lowercase()
        return when {
            WRITING.any { it in r } -> Category.Writing
            "produc" in r -> Category.Production
            ARRANGEMENT.any { it in r } -> Category.Arrangement
            ENGINEERING.any { it in r } -> Category.Engineering
            OTHER.any { it in r } -> Category.Other
            else -> Category.Performance
        }
    }

    /** The categories of a credit, which can hold several roles ("Vocals, Lyrics By"). */
    private fun categories(role: String): Set<Category> = CreditedPeople.roleParts(role).map(::category).toSet()

    /** What a performance role is, whatever its detail: "Electric Guitar" and "Guitar" are both guitar, "Bass Guitar" is bass. */
    internal fun instrument(role: String): String {
        val r = CreditedPeople.baseRole(role).lowercase().replace(Regex("""\s*\[.*?]"""), "")
        return when {
            "bassoon" in r -> "bassoon"
            "bass drum" in r -> "drum"
            Regex("""\bbass\b""").containsMatchIn(r) -> "bass"
            "drum" in r -> "drum"
            "vocal" in r || "voice" in r || "singer" in r -> "vocal"
            "guitar" in r -> "guitar"
            "keyboard" in r || r == "keys" -> "keyboard"
            else -> r.substringAfterLast(' ').removeSuffix("s")
        }
    }

    fun normalize(name: String): String =
        Normalizer.normalize(name, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()
            .replace(Regex("""\s*\(\d+\)$"""), "").replace(Regex("[^a-z0-9]+"), " ").trim()

    private fun personKey(c: CreditDto) = if (c.artistId > 0) "#${c.artistId}" else "n:${normalize(c.name)}"

    /**
     * Another edition's tracks → indexes in the record's tracklist: by position, then by title (without notes and a leading article), then the one
     * track left on both sides, then (when [byOrder]) by order if the counts agree. Editions are often resequenced: the order is a guess that
     * only the MusicBrainz release chosen for its track count is trusted with.
     */
    internal fun matchTracks(record: RecordDto, mb: List<MbTrack>, byOrder: Boolean = true): Map<Int, Int> {
        val discogs = record.tracklist.withIndex().filter { it.value.type == "track" && it.value.position.isNotBlank() }
        fun pos(s: String) = s.filter { it.isLetterOrDigit() }.uppercase()
        fun title(s: String) = normalize(s.replace(Regex("""\(.*?\)"""), "")).replace(Regex("""^(the|a|an) """), "")
        val result = LinkedHashMap<Int, Int>()
        val used = HashSet<Int>()
        mb.forEachIndexed { i, t ->
            discogs.firstOrNull { it.index !in used && pos(it.value.position) == pos(t.number) && t.number.isNotBlank() }
                ?.let { result[i] = it.index; used += it.index }
        }
        mb.forEachIndexed { i, t ->
            if (i in result) return@forEachIndexed
            discogs.firstOrNull { it.index !in used && title(it.value.title) == title(t.title) && title(t.title).isNotEmpty() }
                ?.let { result[i] = it.index; used += it.index }
        }
        // Everything else matched but one track on each side: they are the same song under another title.
        val left = mb.indices.filter { it !in result }
        val free = discogs.filter { it.index !in used }
        if (left.size == 1 && free.size == 1 && mb.size > 2) { result[left.single()] = free.single().index; used += free.single().index }
        if (byOrder && result.size < mb.size && mb.size == discogs.size) {
            mb.indices.filter { it !in result }.forEach { i -> discogs[i].takeIf { it.index !in used }?.let { result[i] = it.index; used += it.index } }
        }
        // Too few in common: probably another edition, not worth guessing.
        return if (result.size * 2 < mb.size || result.isEmpty()) emptyMap() else result
    }

    /**
     * [idByName]: the Discogs id of people known elsewhere in the catalog (normalized name; ambiguous names left out). A person
     * of this record keeps their id; one nobody knows gets [MusicBrainzCredits.syntheticArtistId].
     */
    fun merge(record: RecordDto, mb: MbRelease, idByName: Map<String, Long>): Result {
        val trackMap = matchTracks(record, mb.tracks)
        if (trackMap.isEmpty()) return Result(record, 0, 0, 0)
        val own = HashMap<String, Long>()
        (record.artists.map { it.artistId to it.name } + record.credits.map { it.artistId to it.name } + record.tracklist.flatMap { t -> t.credits.map { it.artistId to it.name } })
            .filter { it.first > 0 }.forEach { own.putIfAbsent(normalize(it.second), it.first) }
        fun idOf(c: MbCredit) = own[normalize(c.name)] ?: idByName[normalize(c.name)] ?: MusicBrainzCredits.syntheticArtistId(c.mbid)

        // What MusicBrainz says, per person: (role, index in the Discogs tracklist, name).
        class Mb(val id: Long, val name: String, val role: String, val track: Int)
        val byPerson = LinkedHashMap<Long, MutableList<Mb>>()
        mb.tracks.forEachIndexed { i, t ->
            val index = trackMap[i] ?: return@forEachIndexed
            t.credits.forEach { c -> byPerson.getOrPut(idOf(c)) { mutableListOf() } += Mb(idOf(c), c.name, c.role, index) }
        }

        var credits = record.credits
        val tracklist = record.tracklist.toMutableList()
        var added = 0
        var replaced = 0
        fun trackCredits(index: Int) = tracklist[index].credits
        byPerson.forEach { (id, items) ->
            val name = items.first().name
            val keys = setOf("#$id", "n:${normalize(name)}")
            // Discogs' credits of this person: on the release (index -1) and on the tracks.
            val theirs = (credits.map { -1 to it } + tracklist.withIndex().flatMap { (i, t) -> t.credits.map { i to it } }).filter { personKey(it.second) in keys }
            val toAdd = mutableListOf<Mb>()
            Category.entries.forEach { category ->
                val mine = items.filter { category(it.role) == category }
                if (mine.isEmpty()) return@forEach
                val discogsHere = theirs.filter { category in categories(it.second.role) }
                when {
                    discogsHere.isEmpty() -> toAdd += mine
                    category != Category.Performance -> Unit
                    // A credit mixing performing and other roles can't be taken apart: Discogs stays.
                    discogsHere.any { categories(it.second.role).size > 1 } -> Unit
                    betterDetail(discogsHere.map { it.second }, hasTracks = discogsHere.any { it.first >= 0 || it.second.tracks != null }, mine = mine.map { it.role to it.track }, trackCount = trackMap.size) -> {
                        credits = credits.filterNot { it in discogsHere.map { d -> d.second } }
                        discogsHere.filter { it.first >= 0 }.groupBy({ it.first }, { it.second }).forEach { (i, gone) ->
                            tracklist[i] = tracklist[i].copy(credits = trackCredits(i).filterNot { it in gone })
                        }
                        toAdd += mine
                        replaced++
                    }
                }
            }
            toAdd.distinctBy { Triple(it.role, it.track, it.id) }.forEach { m ->
                tracklist[m.track] = tracklist[m.track].copy(credits = trackCredits(m.track) + CreditDto(id, m.name, null, m.role, null, mb = true))
                added++
            }
        }
        return Result(record.copy(credits = credits, tracklist = tracklist), added, replaced, trackMap.size)
    }

    /** MusicBrainz tells more of what a person plays: an instrument Discogs doesn't have, or the tracks when Discogs gives none. */
    private fun betterDetail(discogs: List<CreditDto>, hasTracks: Boolean, mine: List<Pair<String, Int>>, trackCount: Int): Boolean {
        val d = discogs.flatMap { CreditedPeople.roleParts(it.role) }.map(::instrument).toSet()
        val m = mine.flatMap { CreditedPeople.roleParts(it.first) }.map(::instrument).toSet()
        if ((m - d).isNotEmpty()) return true
        return !hasTracks && m.containsAll(d) && mine.map { it.second }.distinct().size < trackCount
    }

    /** The Discogs id of each person who has exactly one in the catalog (by normalized name); homonyms are left out. */
    fun idsByName(records: List<RecordDto>): Map<String, Long> {
        val all = records.flatMap { r ->
            r.artists.map { it.artistId to it.name } + r.credits.map { it.artistId to it.name } + r.tracklist.flatMap { t -> t.credits.map { it.artistId to it.name } }
        }.filter { it.first > 0 && it.first < MusicBrainzCredits.SYNTHETIC_BASE }
        return all.groupBy({ normalize(it.second) }, { it.first }).mapValues { it.value.distinct() }
            .filter { it.value.size == 1 && it.key.isNotEmpty() }.mapValues { it.value.single() }
    }
}
