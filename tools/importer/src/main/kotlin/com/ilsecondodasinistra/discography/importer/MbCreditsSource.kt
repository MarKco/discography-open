package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.CreditMerge
import com.ilsecondodasinistra.discography.core.catalog.MbFetch
import com.ilsecondodasinistra.discography.core.catalog.MbFind
import com.ilsecondodasinistra.discography.core.catalog.MbRelease
import com.ilsecondodasinistra.discography.core.catalog.MusicBrainzCredits
import com.ilsecondodasinistra.discography.core.catalog.array
import com.ilsecondodasinistra.discography.core.catalog.int
import com.ilsecondodasinistra.discography.core.catalog.long
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.obj
import com.ilsecondodasinistra.discography.core.catalog.str
import java.io.File
import java.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * The MusicBrainz release to take the credits of a Discogs [release] from: Discogs master → the release group linked to it → the
 * best edition in it; for a release whose master isn't linked, the MusicBrainz release linked to the Discogs release itself.
 * Exact links only, no name matching. With a [brainz] client the answers are asked for (and cached); without, only the cache is read
 * (what `build` does). An edition with the wrong number of tracks is skipped for the next candidate (up to three).
 */
internal fun mbReleaseFor(release: JsonObject, cache: File, brainz: MusicBrainzClient?): MbRelease? {
    fun fetch(key: String, url: String): MbFetch {
        val text = brainz?.get(key, url) ?: File(cache, "musicbrainz/$key.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }
        return if (text != null) MbFetch.Body(text) else MbFetch.Missing
    }
    val id = release.long("id") ?: return null
    val tracks = release.array("tracklist").count { it.obj()?.str("type_") == "track" }
    return (MusicBrainzCredits.find(release.long("master_id"), id, release.int("year"), release.str("country"), tracks, ::fetch) as? MbFind.Found)?.release
}

/**
 * Merges the cached MusicBrainz credits (see [CreditMerge]) into [records]; [release] gives the cached Discogs release of a record.
 * Records without a cached MusicBrainz release stay as they are, and so do those that already carry MusicBrainz credits (idempotent).
 */
internal fun mergeMusicBrainzCredits(records: List<RecordDto>, cache: File, release: (Long) -> JsonObject?): List<RecordDto> {
    val idByName = CreditMerge.idsByName(records)
    val byRelease = HashMap<Long, MbRelease?>()
    var merged = 0
    var added = 0
    var replaced = 0
    val out = records.map { record ->
        if (record.credits.any { it.mb } || record.tracklist.any { t -> t.credits.any { it.mb } }) return@map record
        val discogs = release(record.releaseId) ?: return@map record
        val mb = byRelease.getOrPut(record.releaseId) { mbReleaseFor(discogs, cache, null) } ?: return@map record
        val result = CreditMerge.merge(record, mb, idByName)
        if (result.added > 0 || result.replaced > 0) { merged++; added += result.added; replaced += result.replaced }
        result.record
    }
    if (merged > 0) log("MusicBrainz credits: $merged records enriched, $added credits added, $replaced replaced")
    return out
}

/**
 * Puts the cached MusicBrainz credits into an existing `catalog.json` without rebuilding it: same records, dates, images and
 * everything else, only the credits change (and `generatedAt`, so that the apps reseed). For a catalog that can't be rebuilt
 * from a CSV (e.g. one composed from a CSV and a purchases spreadsheet).
 */
internal fun enrichCatalog(output: File, cache: File, liveOverrides: Map<Long, com.ilsecondodasinistra.discography.core.model.LiveState> = emptyMap()) {
    val file = File(output, "catalog.json")
    val bundle = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(file.readText())
    val withCredits = applySleeveCredits(
        mergeOtherEditionCredits(
            mergeMainReleaseCredits(
                mergeMusicBrainzCredits(bundle.records, cache) { id -> parse(File(cache, "release/$id.json").takeIf { it.exists() }?.readText()) },
                cache,
            ),
            cache,
        ),
    )
    val records = applyWeight(applyLive(withCredits, cache, liveOverrides), cache)
    val updated = bundle.copy(generatedAt = Instant.now().toString(), records = records)
    file.writeText(Json { encodeDefaults = false }.encodeToString(updated))
    File(output, "version.txt").writeText(updated.generatedAt)
    log("Catalog enriched in place: ${records.size} records, ${records.count { r -> r.tracklist.any { t -> t.credits.any { it.mb } } }} with MusicBrainz credits, " +
        "${records.count { r -> r.credits.any { it.main } || r.tracklist.any { t -> t.credits.any { it.main } } }} with credits of the main release")
}

/** The releases of an existing catalog, for the `credits --catalog` step. */
internal fun catalogReleaseIds(output: File): List<Long> =
    Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.map { it.releaseId }.distinct()
