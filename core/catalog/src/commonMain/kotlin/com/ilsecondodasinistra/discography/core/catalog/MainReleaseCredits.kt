package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.CreditedPeople
import com.ilsecondodasinistra.discography.core.model.trackPositionsOf

/**
 * Puts into a [RecordDto] the credits of the main release of its Discogs master (usually the original edition) that the owned pressing lacks:
 * a reissue often has no credits at all while the original lists everyone. The tracks are matched like MusicBrainz's ([CreditMerge.matchTracks]:
 * position, then title, never by order: editions are resequenced; too few in common = another edition, nothing merged). The owned pressing wins:
 *  - a credit is added to a track only if the person has no credit of that kind there (writing, production, performance…, as in [CreditMerge]);
 *  - on a track that already has a writing credit (from Discogs or MusicBrainz) no writing credit is added at all: two sources would otherwise
 *    name two lyricists for one song;
 *  - a credit without a list of tracks (the record) is added to the record only if the person has no credit of that kind anywhere.
 * What is added carries [CreditDto.main], so the app can tell it comes from another edition.
 */
object MainReleaseCredits {
    class Result(val record: RecordDto, val added: Int)

    private fun keys(c: CreditDto): Set<String> =
        setOfNotNull(if (c.artistId > 0) "#${c.artistId}" else null, "n:${CreditMerge.normalize(c.name)}")

    private data class Item(val credit: CreditDto, val mainTracks: Set<Int>?)

    /**
     * [once]: a record that already carries such credits is left alone (the main release step); [OtherEditionCredits] merges again, adding only what is still missing.
     * [lenient] (for [SleeveCreditsMerge], credits read off the sleeve itself): only the very same credit (same person, same role) counts as a duplicate. By default a
     * person who already has a credit of the same kind on a track gets no other there (Guitar vs Electric Guitar), and a track that already has a writing credit gets
     * no other (two sources would otherwise name two lyricists for one song); a sleeve names the words and the music separately and lists every instrument one plays.
     */
    fun merge(record: RecordDto, mainCredits: List<CreditDto>, mainTracklist: List<TrackDto>, once: Boolean = true, lenient: Boolean = false): Result {
        if (once && (record.credits.any { it.main } || record.tracklist.any { t -> t.credits.any { it.main } })) return Result(record, 0)
        val mainTracks = mainTracklist.filter { it.type == "track" && it.position.isNotBlank() }
        if (mainTracks.isEmpty()) return Result(record, 0)
        val trackMap = CreditMerge.matchTracks(record, mainTracks.map { MbTrack(it.position, it.title, emptyList()) }, byOrder = false)
        if (trackMap.isEmpty()) return Result(record, 0)
        val mainPositions = mainTracks.map { it.position }
        val ownTracks = record.tracklist.withIndex().filter { it.value.type == "track" && it.value.position.isNotBlank() }
        val ownPositions = ownTracks.map { it.value.position }
        val allTracks = ownTracks.map { it.index }

        // What the owned pressing says: (person, kind) per track and anywhere, and where it has a writing credit.
        val kinds = allTracks.associateWith { HashSet<Pair<String, CreditMerge.Category>>() }
        val anywhere = HashSet<Pair<String, CreditMerge.Category>>()
        val writingTracks = HashSet<Int>()
        var writingAnywhere = false
        // The same, by exact role, for [lenient].
        val exactKinds = allTracks.associateWith { HashSet<Pair<String, String>>() }
        val exactAnywhere = HashSet<Pair<String, String>>()
        fun own(credit: CreditDto, on: Collection<Int>) {
            CreditedPeople.roleParts(credit.role).forEach { part ->
                val category = CreditMerge.category(part)
                keys(credit).forEach { key ->
                    anywhere += key to category
                    on.forEach { kinds[it]?.add(key to category) }
                    exactAnywhere += key to part.lowercase()
                    on.forEach { exactKinds[it]?.add(key to part.lowercase()) }
                }
                if (category == CreditMerge.Category.Writing) { writingAnywhere = true; writingTracks += on }
            }
        }
        record.credits.forEach { c ->
            val covered = c.tracks?.takeIf { it.isNotBlank() }?.let { trackPositionsOf(it, ownPositions) }.orEmpty()
            own(c, if (covered.isEmpty()) allTracks else ownTracks.filter { it.value.position in covered }.map { it.index })
        }
        record.tracklist.forEachIndexed { i, t -> t.credits.forEach { c -> own(c, listOf(i)) } }

        // What the main release says, with the tracks each credit covers (null = the whole record).
        val items = mutableListOf<Item>()
        mainCredits.forEach { c ->
            val covered = c.tracks?.takeIf { it.isNotBlank() }?.let { trackPositionsOf(it, mainPositions) }.orEmpty()
            items += Item(c, if (covered.isEmpty()) null else mainTracks.indices.filter { mainTracks[it].position in covered }.toSet())
        }
        mainTracks.forEachIndexed { i, t -> t.credits.forEach { c -> items += Item(c, setOf(i)) } }

        // The kinds are compared with the owned pressing only: two roles of the main release for one person ("Engineer, Mixed By") both come in.
        val addedToRecord = HashSet<Pair<String, String>>()
        val addedToTrack = HashSet<Triple<Int, String, String>>()
        var credits = record.credits
        val tracklist = record.tracklist.toMutableList()
        var added = 0
        items.forEach { (credit, covered) ->
            CreditedPeople.roleParts(credit.role).forEach part@{ part ->
                val category = CreditMerge.category(part)
                val keys = keys(credit)
                val taken = CreditDto(credit.artistId, credit.name, credit.anv, part, null, main = true)
                if (covered == null) {
                    val duplicate = if (lenient) keys.any { (it to part.lowercase()) in exactAnywhere }
                    else keys.any { (it to category) in anywhere } || (category == CreditMerge.Category.Writing && writingAnywhere)
                    if (duplicate) return@part
                    if (!addedToRecord.add(keys.first() to part.lowercase())) return@part
                    credits = credits + taken
                    added++
                } else {
                    covered.mapNotNull { trackMap[it] }.forEach { i ->
                        val here = kinds[i] ?: return@forEach
                        val exactHere = exactKinds[i] ?: return@forEach
                        val duplicate = if (lenient) keys.any { (it to part.lowercase()) in exactHere }
                        else keys.any { (it to category) in here } || (category == CreditMerge.Category.Writing && i in writingTracks)
                        if (duplicate) return@forEach
                        if (!addedToTrack.add(Triple(i, keys.first(), part.lowercase()))) return@forEach
                        tracklist[i] = tracklist[i].copy(credits = tracklist[i].credits + taken)
                        added++
                    }
                }
            }
        }
        return Result(record.copy(credits = credits, tracklist = tracklist), added)
    }
}
