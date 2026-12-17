package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.DiscogsMapper
import com.ilsecondodasinistra.discography.core.catalog.str
import java.io.File
import java.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Cleans the Discogs markup of the release notes and artist profiles of [bundle] again, from the cached Discogs responses
 * ([release] and [artist] give them), with the current [DiscogsMapper.cleanMarkup]. Records, artists, images, dates, purchases and
 * credits are left as they are; a record or artist without a cached response keeps its text. Idempotent.
 */
internal fun retextBundle(bundle: CatalogBundle, release: (Long) -> JsonObject?, artist: (Long) -> JsonObject?): CatalogBundle {
    val releases = bundle.records.map { it.releaseId }.distinct().associateWith(release)
    val mapper = DiscogsMapper(releases.values.filterNotNull().fold(emptyMap()) { names, r -> names + DiscogsMapper().artistNames(r) })
    val records = bundle.records.map { record ->
        val discogs = releases[record.releaseId] ?: return@map record
        val notes = discogs.str("notes")?.let(mapper::cleanMarkup)
        if (notes == record.releaseNotes) record else record.copy(releaseNotes = notes)
    }
    val artists = bundle.artists.map { a ->
        val profile = artist(a.id)?.let { mapper.artist(a.id, it, null).profile } ?: return@map a
        if (profile == a.profile) a else a.copy(profile = profile)
    }
    return bundle.copy(records = records, artists = artists)
}

/**
 * Puts the current markup cleaning into an existing `catalog.json` without rebuilding it (see [retextBundle]); for a catalog that
 * can't be rebuilt from a CSV (see `tools/CATALOG-FROZEN`). Writes nothing when no text changes, otherwise a new `generatedAt` so the apps reseed.
 */
internal fun retextCatalog(output: File, cache: File) {
    val file = File(output, "catalog.json")
    val bundle = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(file.readText())
    fun cached(kind: String, id: Long) = parse(File(cache, "$kind/$id.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() })
    val updated = retextBundle(bundle, { cached("release", it) }, { cached("artist", it) })
    val notes = bundle.records.indices.count { bundle.records[it].releaseNotes != updated.records[it].releaseNotes }
    val profiles = bundle.artists.indices.count { bundle.artists[it].profile != updated.artists[it].profile }
    if (notes + profiles == 0) {
        log("Texts already clean: nothing changed")
        return
    }
    val stamped = updated.copy(generatedAt = Instant.now().toString())
    file.writeText(Json { encodeDefaults = false }.encodeToString(stamped))
    File(output, "version.txt").writeText(stamped.generatedAt)
    log("Texts cleaned in place: $notes release notes and $profiles artist profiles changed, ${stamped.records.size} records untouched otherwise")
}
