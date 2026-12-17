package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.catalog.CreditMerge
import com.ilsecondodasinistra.discography.core.catalog.ShopTable
import com.ilsecondodasinistra.discography.core.catalog.MbRelease
import com.ilsecondodasinistra.discography.core.catalog.ArtistDto
import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.CollectionInfo
import com.ilsecondodasinistra.discography.core.catalog.DiscogsMapper
import com.ilsecondodasinistra.discography.core.catalog.ImageDto
import com.ilsecondodasinistra.discography.core.catalog.MarketDto
import com.ilsecondodasinistra.discography.core.catalog.MarketParser
import com.ilsecondodasinistra.discography.core.catalog.MusicBrainz
import com.ilsecondodasinistra.discography.core.catalog.OriginalRelease
import com.ilsecondodasinistra.discography.core.catalog.PurchaseOverride
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.applyOverride
import com.ilsecondodasinistra.discography.core.catalog.withOrigin
import com.ilsecondodasinistra.discography.core.catalog.overridesFor
import com.ilsecondodasinistra.discography.core.catalog.array
import com.ilsecondodasinistra.discography.core.catalog.long
import com.ilsecondodasinistra.discography.core.catalog.obj
import com.ilsecondodasinistra.discography.core.catalog.str
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Turns the CSV + cached Discogs responses into `catalog.json` and WebP images. */
class CatalogBuilder(
    private val rows: List<Map<String, String>>,
    private val cache: File,
    private val output: File,
    private val purchaseOverrides: List<PurchaseOverride> = emptyList(),
    private val countryOverrides: Map<Long, String> = emptyMap(),
    private val originOverrides: Map<Long, ArtistOrigin> = emptyMap(),
    private val genderOverrides: Map<Long, String> = emptyMap(),
    private val originalDateOverrides: Map<Long, String> = emptyMap(),
    private val liveOverrides: Map<Long, LiveState> = emptyMap(),
    /** Shops of the purchase notes: [ShopTable.COMMON] plus `tools/shops.json`. */
    private val shops: ShopTable = ShopTable.COMMON,
    /** `--prune`: allow dropping many images or records at once (see [massPruneBlocked], [recordChangesBlocked]). */
    private val allowMassPrune: Boolean = false,
) {
    private val artistNames = mutableMapOf<Long, String>()
    private val mapper = DiscogsMapper(artistNames, shops)
    private val conversions = mutableListOf<Conversion>()

    fun build() {
        val releases = rows.mapNotNull { it["release_id"]?.toLongOrNull() }.distinct()
            .associateWith { parse(cached("release", it)) }
        releases.values.filterNotNull().forEach(::collectArtistNames)

        val occurrences = mutableMapOf<Long, Int>()
        val discogsRecords = rows.mapNotNull { row ->
            val id = row["release_id"]?.toLongOrNull() ?: return@mapNotNull null
            val n = (occurrences[id] ?: 0) + 1
            occurrences[id] = n
            record(row, id, if (n == 1) "$id" else "$id-$n", releases[id])
        }
        val records = applySleeveCredits(mergeOtherEditionCredits(mergeMainReleaseCredits(mergeMusicBrainzCredits(discogsRecords, cache) { releases[it] }, cache), cache))
        // Before converting or deleting anything: a CSV of another collection (or a stale one) would replace the catalog.
        val before = existingRecordIds()
        if (recordChangesBlocked(before, records.map { it.identity() }.toSet(), allowMassPrune)) {
            val now = records.map { it.identity() }.toSet()
            error("Aborted: this build would change ${(before - now).size + (now - before).size} of ${before.size} records of the catalog already there " +
                "(${(before - now).size} gone, ${(now - before).size} new): wrong CSV? Nothing was changed. Pass --prune if the collection really changed that much.")
        }
        val artists = records.flatMap { it.artists }.map { it.artistId }.distinct()
            .filter { it !in IGNORED_ARTISTS }
            .mapNotNull { id -> parse(cached("artist", id))?.let { artist(id, it) } }

        val market = releases.keys.mapNotNull(::marketOf)
        convertImages()
        // An image cwebp couldn't convert (corrupt download…) is left out rather than pointing to a missing file.
        fun converted(path: String) = File(output, path).exists()
        val bundle = CatalogBundle(
            version = CATALOG_VERSION,
            generatedAt = Instant.now().toString(),
            records = records.map { r -> r.copy(images = r.images.filter { converted(it.path) && converted(it.thumbPath) }) },
            artists = artists.map { a -> val path = a.imagePath; if (path == null || converted(path)) a else a.copy(imagePath = null) },
            market = market,
        )
        val missing = records.sumOf { it.images.size } - bundle.records.sumOf { it.images.size } +
            artists.count { it.imagePath != null } - bundle.artists.count { it.imagePath != null }
        if (missing > 0) log("  ! $missing images left out: conversion failed")
        output.mkdirs()
        val unused = unusedImages(bundle)
        val onDisk = File(output, "images").walkTopDown().count { it.isFile }
        // Before touching anything: a cache that is missing (fresh clone: tools/cache is git-ignored) would build every record
        // without images and delete all the committed ones.
        if (massPruneBlocked(unused.size, onDisk, allowMassPrune)) {
            error("Aborted: this build would drop ${unused.size} of $onDisk images. The release/image cache in tools/cache is probably incomplete " +
                "(run fetch and images first). Nothing was changed. Pass --prune if so many images really have to go.")
        }
        removeUnusedImages(unused)
        File(output, "catalog.json").writeText(Json { encodeDefaults = false }.encodeToString(bundle))
        // Tiny marker read at every launch: the app parses catalog.json only when it changes.
        File(output, "version.txt").writeText(bundle.generatedAt)
        val size = output.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        log("Catalog: ${records.size} records, ${artists.size} artists, ${market.size} prices, ${conversions.size} images, ${size / 1_048_576} MB")
    }

    /** (release, dateAdded) of the records in the catalog.json already in [output]: what a copy of the collection is known by. */
    private fun existingRecordIds(): Set<Pair<Long, String>> {
        val file = File(output, "catalog.json").takeIf { it.exists() } ?: return emptySet()
        return Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(file.readText()).records.map { it.identity() }.toSet()
    }

    private fun RecordDto.identity() = releaseId to dateAdded

    /** The Discogs prices fetched by the `market` step (none for releases that were never fetched). */
    private fun marketOf(releaseId: Long): MarketDto? {
        val entry = File(cache, "market/$releaseId.json").takeIf { it.exists() }?.let { parse(it.readText()) } ?: return null
        val date = entry["fetchedAt"]?.jsonPrimitive?.content?.let(LocalDate::parse) ?: return null
        return MarketParser.parse(releaseId, date, entry["suggestions"] as? JsonObject, entry["stats"] as? JsonObject)
    }

    private fun cached(kind: String, id: Long) =
        File(cache, "$kind/$id.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }

    private fun collectArtistNames(release: JsonObject) {
        artistNames += mapper.artistNames(release)
    }

    private fun record(row: Map<String, String>, id: Long, key: String, release: JsonObject?): RecordDto {
        val master = release?.long("master_id")?.takeIf { it > 0 }?.let { parse(cached("master", it)) }
        val info = CollectionInfo(
            formatDisplay = row["Format"].orEmpty(),
            catalogNumber = row["Catalog#"].orEmpty(),
            labelDisplay = row["Label"].orEmpty(),
            rating = row["Rating"]?.toIntOrNull(),
            folder = row["CollectionFolder"].orEmpty(),
            dateAdded = row["Date Added"].orEmpty(),
            mediaCondition = row["Collection Media Condition"]?.takeIf { it.isNotBlank() },
            sleeveCondition = row["Collection Sleeve Condition"]?.takeIf { it.isNotBlank() },
            collectionNotes = row["Collection Notes"]?.trim()?.takeIf { it.isNotBlank() },
            fallbackTitle = row["Title"].orEmpty(),
            fallbackArtist = row["Artist"].orEmpty(),
            fallbackYear = row["Released"]?.toIntOrNull(),
        )
        // First release: MusicBrainz's date of the master and the master's main release (both only read from the caches).
        val brainzDate = release?.long("master_id")?.takeIf { it > 0 }?.let { cachedBrainzDate(cache, it) }
        val mainReleaseDate = master?.long("main_release")?.let { parse(cached("release", it)) }?.str("released")
        val built = mapper.record(info, id, key, release, master, release?.let { images(id, it) }.orEmpty(), brainzDate, mainReleaseDate)
        val dated = originalDateOverrides[id]?.let { built.copy(originalReleased = OriginalRelease.clean(it)) } ?: built
        val record = dated.copy(live = liveFor(dated, cache, liveOverrides))
        val override = overridesFor(purchaseOverrides, record) ?: return record
        return record.copy(purchase = applyOverride(record.purchase, override))
    }

    private fun images(id: Long, release: JsonObject): List<ImageDto> =
        mapper.images(id, release) { index ->
            val source = File(cache, "img/r/$id/$index.jpg").takeIf { it.exists() } ?: return@images false
            val path = "images/r/$id/$index.webp"
            val thumb = "images/r/$id/${index}_t.webp"
            conversions += Conversion(source, File(output, path), File(output, thumb))
            true
        }

    private fun artist(id: Long, a: JsonObject): ArtistDto {
        val source = File(cache, "img/a/$id.jpg").takeIf { it.exists() }
        val path = source?.let {
            val path = "images/a/$id.webp"
            conversions += Conversion(it, File(output, path), null)
            path
        }
        val dto = mapper.artist(id, a, path)
        val origin = originOverrides[id]
        val match = brainzMatch(id, dto.name, origin)
        // A hand-made country wins ("" = unknown on purpose), then the one in the origin overrides.
        val country = countryOverrides[id]?.takeIf(String::isNotBlank)
            ?: origin?.country?.takeIf { id !in countryOverrides }
            ?: match?.country.takeIf { id !in countryOverrides }
        val memberGenders = if (match?.type == "Group") readMemberGenders(cache, id) else ""
        val withOrigin = dto.withOrigin(match, country, memberGenders = memberGenders)
        // A hand-made gender wins ("" = unknown on purpose, also for the members of a band).
        val artist = genderOverrides[id]?.let { code -> withOrigin.copy(gender = code.takeIf(String::isNotBlank), memberGenders = if (code.isBlank()) "" else withOrigin.memberGenders) } ?: withOrigin
        // Type and years written by hand replace what the search said; anything left out stays as it was.
        return if (origin == null) artist else artist.copy(
            type = origin.type ?: artist.type,
            beginYear = origin.beginYear ?: artist.beginYear,
            endYear = origin.endYear ?: artist.endYear,
            ended = origin.ended ?: artist.ended,
            brainzChecked = true,
        )
    }

    /** What the cached MusicBrainz search says about the artist (null when never searched or no good match). */
    private fun brainzMatch(id: Long, name: String, origin: ArtistOrigin?): MusicBrainz.Match? = cachedBrainzMatch(cache, id, name, origin)

    /** WebP files no record or artist points to anymore (a record left the CSV, fewer images). */
    private fun unusedImages(bundle: CatalogBundle): List<File> {
        val used = HashSet<String>()
        bundle.records.forEach { r -> r.images.forEach { used += it.path; used += it.thumbPath } }
        bundle.artists.forEach { a -> a.imagePath?.let { used += it } }
        return File(output, "images").walkTopDown().filter { it.isFile && it.relativeTo(output).invariantSeparatorsPath !in used }.toList()
    }

    /** Takes the [unused] images out of the APK. */
    private fun removeUnusedImages(unused: List<File>) {
        val images = File(output, "images")
        unused.forEach { it.delete() }
        images.walkBottomUp().filter { it.isDirectory && it != images && it.list().isNullOrEmpty() }.forEach { it.delete() }
        if (unused.isNotEmpty()) log("Removed ${unused.size} unused images")
    }

    private fun convertImages() {
        val pending = conversions.filter { !it.target.exists() || (it.thumb != null && !it.thumb.exists()) }
        log("Converting ${pending.size} images to WebP")
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
        pending.forEach { c ->
            pool.execute {
                c.target.parentFile.mkdirs()
                cwebp(c.source, c.target, quality = 82, maxSide = null)
                c.thumb?.let { cwebp(c.source, it, quality = 72, maxSide = THUMB_SIZE) }
            }
        }
        pool.shutdown()
        pool.awaitTermination(1, TimeUnit.DAYS)
    }

    private fun cwebp(source: File, target: File, quality: Int, maxSide: Int?) {
        val resize = maxSide?.let { listOf("-resize", "$it", "0", "-resize_mode", "down_only") }.orEmpty()
        val process = ProcessBuilder(
            listOf("cwebp", "-quiet", "-mt", "-metadata", "none", "-q", "$quality") + resize +
                listOf(source.path, "-o", target.path),
        ).redirectErrorStream(true).start()
        val out = process.inputStream.bufferedReader().readText()
        if (process.waitFor() != 0) {
            log("  ! cwebp ${source.path}: $out")
            target.delete()
        }
    }

    private data class Conversion(val source: File, val target: File, val thumb: File?)

    private companion object {
        const val CATALOG_VERSION = 1
        const val THUMB_SIZE = 240
    }
}

/**
 * Dropping a handful of images is normal (a record left the CSV); dropping more than a tenth of them, and more than
 * [MIN_MASS_PRUNE] files, means the cache the build reads is incomplete. Only `--prune` allows it.
 */
internal fun massPruneBlocked(unused: Int, onDisk: Int, allowed: Boolean): Boolean =
    !allowed && unused > MIN_MASS_PRUNE && unused * 10 > onDisk

/**
 * The records of a rebuilt catalog are the ones of the old one plus a few bought since: more than a tenth of them (and more than
 * [MIN_MASS_PRUNE]) coming or going means the CSV is the wrong one. [before] and [after] hold (release, dateAdded) of each record;
 * an empty [before] is a first build. Only `--prune` allows it.
 */
internal fun recordChangesBlocked(before: Set<Pair<Long, String>>, after: Set<Pair<Long, String>>, allowed: Boolean): Boolean {
    if (allowed || before.isEmpty()) return false
    val changed = (before - after).size + (after - before).size
    return changed > MIN_MASS_PRUNE && changed * 10 > before.size
}

private const val MIN_MASS_PRUNE = 25
