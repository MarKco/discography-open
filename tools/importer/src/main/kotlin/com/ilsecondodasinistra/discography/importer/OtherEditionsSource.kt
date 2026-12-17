package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.DiscogsMapper
import com.ilsecondodasinistra.discography.core.catalog.OtherEditionCredits
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.array
import com.ilsecondodasinistra.discography.core.catalog.long
import com.ilsecondodasinistra.discography.core.catalog.obj
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Editions of a master asked for at most (the list Discogs returns for a popular master is long: the first ones are enough). */
private const val MAX_EDITIONS = 8

private fun versionsFile(cache: File, masterId: Long) = File(cache, "versions/$masterId.json")

/** The ids of the cached editions of a master other than [own]; empty when the list was never fetched. */
private fun editionIds(cache: File, masterId: Long, own: Long): List<Long> =
    versionsFile(cache, masterId).takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }?.let { parse(it) }
        ?.array("versions")?.mapNotNull { it.obj()?.long("id") }?.filter { it != own }?.take(MAX_EDITIONS).orEmpty()

/**
 * Step `editions`: for the records of the existing catalog.json that are still poor in credits ([OtherEditionCredits.MAX_PEOPLE]), asks Discogs for the
 * editions of their master (`masters/<id>/versions`, cached in `versions/<masterId>.json`) and fetches the first few into the release cache.
 * Resumable (everything is cached); ~1 s per call. `build` / `enrich-catalog` then merge the cache ([mergeOtherEditionCredits]).
 */
internal fun fetchOtherEditions(output: File, client: DiscogsClient, cache: File) {
    val bundle = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText())
    val poor = bundle.records.filter { (it.masterId ?: 0) > 0 && OtherEditionCredits.people(it) <= OtherEditionCredits.MAX_PEOPLE }
        .distinctBy { it.releaseId }
    log("${poor.size} releases with at most ${OtherEditionCredits.MAX_PEOPLE} credited people")
    var fetched = 0
    poor.forEachIndexed { index, record ->
        val master = record.masterId ?: return@forEachIndexed
        val file = versionsFile(cache, master)
        if (!file.exists()) {
            log("${index + 1}/${poor.size}: ${record.title} (master $master)")
            val body = try { client.getFresh("masters/$master/versions?per_page=$MAX_EDITIONS&page=1") } catch (e: GaveUp) { log("  ! skipped: ${e.message}"); return@forEachIndexed }
            file.writeAtomically(body ?: "")
        }
        editionIds(cache, master, record.releaseId).forEach { id ->
            if (!client.isCached("release", id)) fetched++
            client.get("release", id)
        }
    }
    log("Editions fetched: $fetched releases")
}

/**
 * Adds to each poor record the credits of the best other edition of its master (see [OtherEditionCredits]). Only the cache is read (step `editions`);
 * records without a cached edition stay as they are.
 */
internal fun mergeOtherEditionCredits(records: List<RecordDto>, cache: File): List<RecordDto> {
    val mapper = DiscogsMapper()
    val releases = HashMap<Long, JsonObject?>()
    var merged = 0
    var added = 0
    val out = records.map { record ->
        val master = record.masterId?.takeIf { it > 0 } ?: return@map record
        if (OtherEditionCredits.people(record) > OtherEditionCredits.MAX_PEOPLE) return@map record
        val editions = editionIds(cache, master, record.releaseId).mapNotNull { id ->
            releases.getOrPut(id) { File(cache, "release/$id.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }?.let { parse(it) } }
                ?.let { OtherEditionCredits.Edition(id, mapper.credits(it), mapper.tracklist(it)) }
        }
        val result = OtherEditionCredits.merge(record, editions)
        if (result.added > 0) { merged++; added += result.added }
        result.record
    }
    if (merged > 0) log("Other edition credits: $merged records enriched, $added credits added")
    return out
}
