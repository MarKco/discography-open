package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.int
import java.io.File

/**
 * Sets `estimatedWeight` (Discogs' `estimated_weight`, grams) on every record from the cached release responses; idempotent, nothing else changes.
 * A record without a cached response keeps what it has.
 */
internal fun applyWeight(records: List<RecordDto>, cache: File): List<RecordDto> {
    val weights = HashMap<Long, Int?>()
    var changed = 0
    val out = records.map { r ->
        val weight = weights.getOrPut(r.releaseId) {
            File(cache, "release/${r.releaseId}.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }?.let(::parse)?.int("estimated_weight")?.takeIf { it > 0 }
        } ?: return@map r
        if (weight == r.estimatedWeight) r else { changed++; r.copy(estimatedWeight = weight) }
    }
    log("Weight: $changed records changed, ${out.count { it.estimatedWeight != null }} of ${out.size} have an estimate")
    return out
}
