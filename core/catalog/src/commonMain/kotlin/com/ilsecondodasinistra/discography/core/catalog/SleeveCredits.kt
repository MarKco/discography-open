package com.ilsecondodasinistra.discography.core.catalog

import java.util.UUID
import kotlinx.serialization.Serializable

/** One credit read by hand from the owned pressing (sleeve, booklet, label): [tracks] as Discogs writes them ("A1, A3"), null = the whole record. */
@Serializable
data class SleeveCreditEntry(val name: String, val role: String, val tracks: String? = null)

/**
 * Credits typed in by hand for one release (`tools/sleeve-credits.json`), for records no database knows well: read off the sleeve by the collector
 * (or from photos of it). [source] says where, for the human reading the file. Same rules as the other late sources ([MainReleaseCredits.merge]):
 * the pressing's own Discogs credits, MusicBrainz and the other editions win, only what is missing is added, flagged [CreditDto.main];
 * a credit with tracks lands on those tracks, one without on the record. Applying twice adds nothing more.
 */
@Serializable
data class SleeveCredits(
    val releaseId: Long,
    val source: String? = null,
    val credits: List<SleeveCreditEntry>,
    /**
     * Hand-made credits of the record itself (flagged [CreditDto.main], not those on tracks) to take out before [credits] are merged, by person and role: for a
     * reading corrected by a better source (the sleeve of Oracoli says who plays the tenor sax, the Wikipedia list it replaces said another) or narrowed to some
     * tracks. Never touches the credits of Discogs or MusicBrainz.
     */
    val remove: List<SleeveCreditEntry> = emptyList(),
)

object SleeveCreditsMerge {
    /**
     * The person's Discogs id when the catalog knows the name ([idByName], as for MusicBrainz credits), else a stable synthetic id derived from the name
     * (≥ 10^12, like [MusicBrainzCredits.syntheticArtistId]) so that every `id > 0` rule of the app holds and the person gets a name-only page.
     */
    private fun idOf(name: String, idByName: Map<String, Long>): Long {
        val key = CreditMerge.normalize(name)
        return idByName[key] ?: MusicBrainzCredits.syntheticArtistId(UUID.nameUUIDFromBytes("sleeve-credit:$key".toByteArray()).toString())
    }

    private fun withoutRemoved(record: RecordDto, remove: List<SleeveCreditEntry>): RecordDto {
        if (remove.isEmpty()) return record
        val gone = remove.mapTo(HashSet()) { CreditMerge.normalize(it.name) to it.role.lowercase() }
        // Only the credits of the record itself: the ones on tracks are what the same file adds (Treves' harmonica on two tracks replaces the one on the whole record).
        return record.copy(credits = record.credits.filter { !it.main || (CreditMerge.normalize(it.name) to it.role.lowercase()) !in gone })
    }

    fun apply(record: RecordDto, override: SleeveCredits, idByName: Map<String, Long>): MainReleaseCredits.Result {
        val credits = override.credits.map { CreditDto(idOf(it.name, idByName), it.name, null, it.role, it.tracks?.takeIf(String::isNotBlank)) }
        val cleaned = withoutRemoved(record, override.remove)
        // The overrides use the positions of the record itself, so its own tracklist is the "other edition" to match against.
        val result = MainReleaseCredits.merge(cleaned, credits, cleaned.tracklist, once = false, lenient = true)
        // A removal that nothing re-adds is a change too: report the removed credits as a difference so that the caller logs the record.
        return if (cleaned == record) result else MainReleaseCredits.Result(result.record, result.added + 1)
    }
}
