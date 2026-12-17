package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.DiscogsMapper
import com.ilsecondodasinistra.discography.core.catalog.MainReleaseCredits
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.long
import java.io.File
import kotlinx.serialization.json.JsonObject

/** A cached Discogs JSON (`release/<id>.json`, `master/<id>.json`); null when it was never fetched or the answer was a 404 (empty file). */
private fun cached(cache: File, kind: String, id: Long): JsonObject? =
    File(cache, "$kind/$id.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }?.let { parse(it) }

/**
 * Adds to each record the credits of the main release of its master that its own pressing lacks (see [MainReleaseCredits]). Only the cache is
 * read: the main releases are fetched by the `originals` step (and `fetch`). Records without a master, whose pressing is the main release,
 * or whose main release isn't cached stay as they are, and so do those that already carry such credits (idempotent).
 */
internal fun mergeMainReleaseCredits(records: List<RecordDto>, cache: File): List<RecordDto> {
    val mapper = DiscogsMapper()
    val mains = HashMap<Long, JsonObject?>()
    var merged = 0
    var added = 0
    val out = records.map { record ->
        val masterId = record.masterId ?: return@map record
        val mainId = cached(cache, "master", masterId)?.long("main_release")?.takeIf { it > 0 && it != record.releaseId } ?: return@map record
        val main = mains.getOrPut(mainId) { cached(cache, "release", mainId) } ?: return@map record
        val result = MainReleaseCredits.merge(record, mapper.credits(main), mapper.tracklist(main))
        if (result.added > 0) { merged++; added += result.added }
        result.record
    }
    if (merged > 0) log("Main release credits: $merged records enriched, $added credits added")
    return out
}
