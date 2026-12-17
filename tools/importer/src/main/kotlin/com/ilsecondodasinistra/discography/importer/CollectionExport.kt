package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CollectionInfo
import com.ilsecondodasinistra.discography.core.catalog.DiscogsMapper
import com.ilsecondodasinistra.discography.core.catalog.array
import com.ilsecondodasinistra.discography.core.catalog.child
import com.ilsecondodasinistra.discography.core.catalog.int
import com.ilsecondodasinistra.discography.core.catalog.long
import com.ilsecondodasinistra.discography.core.catalog.obj
import com.ilsecondodasinistra.discography.core.catalog.str
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.serialization.json.JsonObject

private val HEADER = listOf(
    "Catalog#", "Artist", "Title", "Label", "Format", "Rating", "Released", "release_id",
    "CollectionFolder", "Date Added", "Collection Media Condition", "Collection Sleeve Condition", "Collection Notes",
)

private val DATE_ADDED = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC)

/**
 * Writes the public collection of [user] as a CSV in the Discogs export format, so the rest of the
 * pipeline (fetch, images, build) works unchanged. Only what the public API exposes: no notes or
 * conditions; a single folder ("All"), so every record goes to "Uncategorized".
 */
fun exportPublicCollection(user: String, client: DiscogsClient): File {
    val mapper = DiscogsMapper()
    val items = mutableListOf<JsonObject>()
    var page = 1
    var pages = 1
    while (page <= pages) {
        // Never cached: a collection grows, and the CSV is dated today.
        val body = client.getFresh("users/$user/collection/folders/0/releases?per_page=100&page=$page&sort=added&sort_order=asc")
            ?: error("Collection of $user not found or not public")
        val json = parse(body) ?: error("Collection of $user: unreadable answer")
        pages = json.child("pagination")?.int("pages") ?: 1
        items += json.array("releases").mapNotNull { it.obj() }
        log("Collection page $page/$pages: ${items.size} items")
        page++
    }

    val rows = items.mapNotNull { item ->
        val basic = item.child("basic_information") ?: return@mapNotNull null
        val id = basic.long("id") ?: return@mapNotNull null
        val added = item.str("date_added")?.let { runCatching { DATE_ADDED.format(OffsetDateTime.parse(it).toInstant()) }.getOrNull() }
            ?: DATE_ADDED.format(Instant.now())
        val info = CollectionInfo.forNewRelease(basic, added)
        val artists = basic.array("artists").mapNotNull { it.obj() }.joinToString(", ") { mapper.cleanName(it.str("name") ?: "") }
        listOf(
            info.catalogNumber, artists, basic.str("title").orEmpty(), info.labelDisplay, info.formatDisplay,
            (item.int("rating") ?: 0).toString(), basic.int("year")?.takeIf { it > 0 }?.toString().orEmpty(), "$id",
            info.folder, added, "", "", "",
        )
    }
    val out = File("$user-collection-${LocalDate.now()}.csv")
    out.writeText(
        (listOf(HEADER) + rows).joinToString("\n", postfix = "\n") { row ->
            row.joinToString(",") { "\"" + it.replace("\"", "\"\"") + "\"" }
        },
    )
    log("Wrote ${out.name}: ${rows.size} records")
    return out
}
