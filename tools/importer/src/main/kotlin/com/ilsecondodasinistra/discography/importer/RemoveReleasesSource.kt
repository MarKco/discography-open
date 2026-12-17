package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.CatalogRemoval
import java.io.File
import java.time.Instant
import kotlinx.serialization.json.Json

/**
 * Step `remove-releases <releaseId>[,<releaseId>…]`: takes releases out of the existing catalog.json and deletes their images (and those of the artists left
 * without a record), with a new `generatedAt` so that the apps reseed. See [CatalogRemoval]. A later `build` from a CSV that still lists the release brings it back:
 * take it out of the Discogs collection too.
 */
internal fun removeReleases(output: File, releaseIds: Set<Long>) {
    val file = File(output, "catalog.json")
    val bundle = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(file.readText())
    val result = CatalogRemoval.remove(bundle, releaseIds)
    if (result.removedRecords.isEmpty()) { log("None of $releaseIds is in the catalog: nothing changed"); return }
    val updated = result.bundle.copy(generatedAt = Instant.now().toString())
    file.writeText(Json { encodeDefaults = false }.encodeToString(updated))
    File(output, "version.txt").writeText(updated.generatedAt)
    var images = 0
    result.removedRecords.map { it.releaseId }.distinct().forEach { id -> File(output, "images/r/$id").takeIf { it.isDirectory }?.let { images += it.listFiles().orEmpty().size; it.deleteRecursively() } }
    result.removedArtists.mapNotNull { it.imagePath }.forEach { path -> if (File(output, path).delete()) images++ }
    log("Removed ${result.removedRecords.size} records (${result.removedRecords.joinToString { "${it.instanceKey} ${it.title}" }}), ${result.removedArtists.size} artists " +
        "(${result.removedArtists.joinToString { it.name }}), $images image files; ${updated.records.size} records left")
}
