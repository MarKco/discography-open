package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CreditMerge
import com.ilsecondodasinistra.discography.core.catalog.SleeveCredits
import com.ilsecondodasinistra.discography.core.catalog.SleeveCreditsMerge
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import java.io.File
import kotlinx.serialization.json.Json

/** `tools/sleeve-credits.json`: credits typed in by hand per release (see [SleeveCredits]); none when the file isn't there. */
internal fun readSleeveCredits(file: File = File("tools/sleeve-credits.json")): List<SleeveCredits> {
    if (!file.exists()) return emptyList()
    return Json { ignoreUnknownKeys = true }.decodeFromString<List<SleeveCredits>>(file.readText()).also { log("${it.size} sleeve credits") }
}

/** Adds the hand-made credits to the records of their release (every copy), after all the other credit sources so that those win. Idempotent. */
internal fun applySleeveCredits(records: List<RecordDto>, overrides: List<SleeveCredits> = readSleeveCredits()): List<RecordDto> {
    if (overrides.isEmpty()) return records
    val byRelease = overrides.groupBy { it.releaseId }
    val idByName = CreditMerge.idsByName(records)
    var enriched = 0
    var added = 0
    val out = records.map { record ->
        var current = record
        byRelease[record.releaseId].orEmpty().forEach { override ->
            val result = SleeveCreditsMerge.apply(current, override, idByName)
            if (result.added > 0) { enriched++; added += result.added }
            current = result.record
        }
        current
    }
    if (added > 0) log("Sleeve credits: $enriched records enriched, $added credits added")
    return out
}
