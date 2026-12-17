package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.DiscogsMapper
import com.ilsecondodasinistra.discography.core.catalog.MusicBrainz
import com.ilsecondodasinistra.discography.core.catalog.OriginalRelease
import com.ilsecondodasinistra.discography.core.catalog.PurchaseOverride
import com.ilsecondodasinistra.discography.core.catalog.ShopTable
import com.ilsecondodasinistra.discography.core.catalog.array
import com.ilsecondodasinistra.discography.core.catalog.int
import com.ilsecondodasinistra.discography.core.catalog.long
import com.ilsecondodasinistra.discography.core.catalog.obj
import com.ilsecondodasinistra.discography.core.catalog.str
import java.io.File
import java.time.LocalDate
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * Builds the offline catalog shipped inside the app.
 *
 * Usage: `./gradlew :tools:importer:run --args="[fetch|images|market|countries|build|all] [csv] [--prune]"`
 *  - collection <user>: writes `<user>-collection-<date>.csv` (Discogs export format) from a PUBLIC collection
 *  - fetch:  release, master and main-artist JSON from the Discogs API (cached in tools/cache)
 *  - images: original images from the Discogs CDN (cached in tools/cache/img)
 *  - countries: artist nationality from MusicBrainz (cached in tools/cache/musicbrainz; fixes in tools/artist-countries.json)
 *  - genders: members of the bands and their gender from MusicBrainz (needs `countries` first; fixes in tools/artist-genders.json)
 *  - originals: date of the first release of each master from MusicBrainz (release group linked to the Discogs master) and the master's main release (cached; fixes in tools/original-dates.json)
 *  - editions: other editions of the master of the records still poor in credits (reads catalog.json, no CSV; then `enrich-catalog` / `build` merge them)
 *  - remove-releases: takes releases (every copy), their images and the artists left without a record out of the existing catalog.json (no CSV)
 *  - enrich-catalog / retext-catalog: MusicBrainz credits / cleaned notes and profiles into the existing catalog.json (no CSV)
 *  - build:  WebP images + catalog.json into core/data/src/main/assets/catalog
 */
fun main(args: Array<String>) {
    val step = args.getOrElse(0) { "all" }
    val token = File("tools/discogs.token").takeIf { it.exists() }?.readText()?.trim()
        ?: System.getenv("DISCOGS_TOKEN")
        ?: error("Missing Discogs token: create tools/discogs.token or set DISCOGS_TOKEN")

    val cache = File("tools/cache")
    val output = File("core/data/src/main/assets/catalog")
    val client = DiscogsClient(token, cache)
    if (step == "collection") {
        val user = args.getOrNull(1) ?: error("Usage: collection <discogs-username>")
        val file = exportPublicCollection(user, client)
        log("Now run: all ${file.name}")
        return
    }
    // Steps on the catalog as it is, no CSV: a catalog composed by hand can't be rebuilt from a CSV (see `tools/CATALOG-FROZEN`).
    if (step == "credits" && "--catalog" in args) {
        fetchCredits(catalogReleaseIds(output), client, MusicBrainzClient(cache), cache)
        return
    }
    if (step == "editions") {
        fetchOtherEditions(output, client, cache)
        return
    }
    if (step == "remove-releases") {
        val ids = args.getOrNull(1)?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.toSet()?.takeIf { it.isNotEmpty() } ?: error("Usage: remove-releases <releaseId>[,<releaseId>…]")
        removeReleases(output, ids)
        return
    }
    if (step == "live") {
        fetchLive(output, MusicBrainzClient(cache), cache, readLiveOverrides())
        return
    }
    if (step == "lyrics") {
        fetchLyrics(output, cache)
        return
    }
    if (step == "lyrics-elyrics") {
        fetchElyricsLyrics(output, cache)
        return
    }
    if (step == "lyrics-studio") {
        fetchStudioLyrics(output, cache)
        return
    }
    if (step == "lyrics-sofasound") {
        fetchSofasoundLyrics(output, cache)
        return
    }
    if (step == "genius-descriptions") {
        fetchGeniusDescriptions(cache)
        return
    }
    if (step == "genius-notes") {
        fetchGeniusNotes(output, cache, args.firstOrNull { it.startsWith("--sample=") }?.removePrefix("--sample=")?.toIntOrNull(), "--build-only" in args)
        return
    }
    if (step == "lyrics-azlyrics") {
        fetchAzLyrics(output, cache)
        return
    }
    if (step == "lyrics-ovh") {
        fetchOvhLyrics(output, cache)
        return
    }
    if (step == "lyrics-toptesti") {
        fetchTopTestiLyrics(output, cache)
        return
    }
    if (step == "lyrics-retry") {
        fetchLyricsRetry(output, cache)
        return
    }
    if (step == "lyrics-rockit") {
        fetchRockitLyrics(output, cache)
        return
    }
    if (step == "enrich-catalog") {
        enrichCatalog(output, cache, readLiveOverrides())
        return
    }
    if (step == "retext-catalog") {
        retextCatalog(output, cache)
        return
    }
    if (step == "build" || step == "all") frozenReason(File("tools/CATALOG-FROZEN"), "--force-rebuild" in args)?.let { error(it) }
    // With several collections in the root a guess could build the wrong one into the APK: ask instead.
    val csv = args.drop(1).firstOrNull { !it.startsWith("--") }?.let(::File) ?: run {
        val found = File(".").listFiles { f -> f.name.endsWith(".csv") }.orEmpty()
        when (found.size) {
            0 -> error("No CSV export found in project root")
            1 -> found.single()
            else -> error("Several CSV exports in project root (${found.joinToString { it.name }}): pass the one to use, e.g. `$step <csv>`")
        }
    }
    val rows = readCsv(csv)
    log("CSV ${csv.name}: ${rows.size} rows")

    if (step == "fetch" || step == "all") fetch(rows, client)
    if (step == "images" || step == "all") downloadImages(rows, client, cache)
    if (step == "market") fetchMarket(rows, client, cache)
    if (step == "countries") fetchCountries(rows, client, MusicBrainzClient(cache), cache)
    if (step == "genders") fetchGenders(rows, client, MusicBrainzClient(cache), cache)
    if (step == "originals") fetchOriginals(rows, client, MusicBrainzClient(cache), cache)
    if (step == "credits") {
        val only = args.firstOrNull { it.startsWith("--only=") }?.removePrefix("--only=")?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.toSet()
        fetchCredits(releaseIds(rows).filter { only == null || it in only }, client, MusicBrainzClient(cache), cache)
    }
    if (step == "build" || step == "all") {
        CatalogBuilder(rows, cache, output, readPurchaseOverrides(), readArtistCountries(), readArtistOrigins(), readArtistGenders(), readOriginalDates(), readLiveOverrides(), readShops(), allowMassPrune = "--prune" in args).build()
    }
}

/**
 * A catalog that can't be rebuilt from a CSV (e.g. one composed from a CSV and a spreadsheet) carries a `tools/CATALOG-FROZEN` file in its data commit:
 * `build`/`all` refuse to run there, whatever CSV is passed. Null = go ahead.
 */
internal fun frozenReason(marker: File, forced: Boolean): String? {
    if (forced || !marker.exists()) return null
    return "Aborted: ${marker.path} says this catalog can't be rebuilt from a CSV.\n${marker.readText().trim()}\n" +
        "Edit it in place with `credits --catalog`, `enrich-catalog` or `retext-catalog`. `--force-rebuild` overrides this."
}

private val json = Json { ignoreUnknownKeys = true }

internal fun parse(text: String?): JsonObject? = text?.let { json.parseToJsonElement(it).jsonObject }

private fun releaseIds(rows: List<Map<String, String>>) =
    rows.mapNotNull { it["release_id"]?.toLongOrNull() }.distinct()

private fun fetch(rows: List<Map<String, String>>, client: DiscogsClient) {
    val ids = releaseIds(rows)
    val start = System.currentTimeMillis()
    ids.forEachIndexed { index, id ->
        if (!client.isCached("release", id)) log("release ${index + 1}/${ids.size}: $id")
        client.get("release", id)
    }
    val releases = ids.mapNotNull { parse(client.get("release", it)) }

    val masters = releases.mapNotNull { it.long("master_id")?.takeIf { id -> id > 0 } }.distinct()
    masters.forEachIndexed { index, id ->
        if (!client.isCached("master", id)) log("master ${index + 1}/${masters.size}: $id")
        client.get("master", id)
    }

    val artists = releases.flatMap { r -> r.array("artists").mapNotNull { it.obj()?.long("id") } }
        .filter { it !in IGNORED_ARTISTS }.distinct()
    artists.forEachIndexed { index, id ->
        if (!client.isCached("artist", id)) log("artist ${index + 1}/${artists.size}: $id")
        client.get("artist", id)
    }
    log("Fetch done in ${(System.currentTimeMillis() - start) / 60_000} min")
}

private fun downloadImages(rows: List<Map<String, String>>, client: DiscogsClient, cache: File) {
    val jobs = mutableListOf<Pair<String, File>>()
    releaseIds(rows).forEach { id ->
        val release = parse(client.get("release", id)) ?: return@forEach
        release.array("images").forEachIndexed { index, image ->
            val uri = image.obj()?.str("uri") ?: return@forEachIndexed
            jobs += uri to File(cache, "img/r/$id/$index.jpg")
        }
        release.array("artists").mapNotNull { it.obj()?.long("id") }.filter { it !in IGNORED_ARTISTS }.forEach { artistId ->
            val artist = parse(client.get("artist", artistId)) ?: return@forEach
            val uri = artist.array("images").firstOrNull()?.obj()?.str("uri") ?: return@forEach
            jobs += uri to File(cache, "img/a/$artistId.jpg")
        }
    }
    val pending = jobs.distinctBy { it.second.path }.filterNot { it.second.exists() }
    log("Images: ${jobs.size} total, ${pending.size} to download")
    val done = AtomicInteger()
    val pool = Executors.newFixedThreadPool(4)
    pending.forEach { (url, file) ->
        pool.execute {
            client.download(url, file)
            val n = done.incrementAndGet()
            if (n % 100 == 0) log("  images $n/${pending.size}")
        }
    }
    pool.shutdown()
    pool.awaitTermination(1, TimeUnit.DAYS)
    log("Images done")
}

/** "Various" and "Unknown Artist" have huge, useless artist pages. */
internal val IGNORED_ARTISTS = DiscogsMapper.IGNORED_ARTISTS

/** The shops of the purchase notes: the common ones plus the collector's own in `tools/shops.json` (see [ShopTable]). */
private fun readShops(): ShopTable {
    val file = File("tools/shops.json").takeIf { it.exists() } ?: return ShopTable.COMMON
    return (ShopTable.COMMON + ShopTable.fromJson(file.readText())).also { log("${it.shops.size} shop patterns") }
}

/** Hand-made purchase data for notes the parser can't read (see `PurchaseOverride`). */
private fun readPurchaseOverrides(): List<PurchaseOverride> {
    val file = File("tools/purchase-overrides.json").takeIf { it.exists() } ?: return emptyList()
    return Json { ignoreUnknownKeys = true }.decodeFromString<List<PurchaseOverride>>(file.readText())
        .also { log("${it.size} purchase overrides") }
}

/**
 * Discogs prices of every release: `price_suggestions` (euro, per condition) and, only when Discogs has
 * no suggestion, `stats` (lowest price for sale). One cache file per release holds the day it was fetched;
 * a rerun the same day continues where an interrupted one stopped, any other day starts over (prices move).
 */
private fun fetchMarket(rows: List<Map<String, String>>, client: DiscogsClient, cache: File) {
    val ids = releaseIds(rows)
    val today = LocalDate.now().toString()
    var fetched = 0
    ids.forEachIndexed { index, id ->
        val file = File(cache, "market/$id.json")
        if (file.exists() && parse(file.readText())?.str("fetchedAt") == today) return@forEachIndexed
        val suggestions = parse(client.getFresh("marketplace/price_suggestions/$id"))
        val stats = if (suggestions.isNullOrEmpty()) parse(client.getFresh("marketplace/stats/$id?curr_abbr=EUR")) else null
        file.writeAtomically(JsonObject(mapOf("fetchedAt" to JsonPrimitive(today), "suggestions" to (suggestions ?: JsonNull), "stats" to (stats ?: JsonNull))).toString())
        if (++fetched % 50 == 0) log("market ${index + 1}/${ids.size}")
    }
    log("Market: $fetched releases fetched, ${ids.size - fetched} already done today")
}

/** Hand-made nationalities (Discogs artist id → ISO country, "" = leave unknown) for what MusicBrainz gets wrong or doesn't know. */
private fun readArtistCountries(): Map<Long, String> {
    val file = File("tools/artist-countries.json").takeIf { it.exists() } ?: return emptyMap()
    return Json.decodeFromString<Map<String, String>>(file.readText()).mapKeys { it.key.toLong() }
        .also { log("${it.size} artist country overrides") }
}

/**
 * Hand-made MusicBrainz data for artists the search by Discogs name gets wrong or doesn't find (`tools/artist-origins.json`,
 * Discogs artist id → this). [search] = look it up under another name ("Wovenhand", or the leader of the band); the other
 * fields replace what the search says (years and [ended] are free to leave out: they stay unknown).
 */
@kotlinx.serialization.Serializable
data class ArtistOrigin(
    val search: String? = null,
    val country: String? = null,
    val type: String? = null,
    val beginYear: Int? = null,
    val endYear: Int? = null,
    val ended: Boolean? = null,
)

fun readArtistOrigins(): Map<Long, ArtistOrigin> {
    val file = File("tools/artist-origins.json").takeIf { it.exists() } ?: return emptyMap()
    return Json.decodeFromString<Map<String, ArtistOrigin>>(file.readText()).mapKeys { it.key.toLong() }
        .also { log("${it.size} artist origin overrides") }
}

/** Hand-made genders (Discogs artist id → "M", "F", "O" or "" = unknown on purpose; on a band it is the verdict of the band). */
private fun readArtistGenders(): Map<Long, String> {
    val file = File("tools/artist-genders.json").takeIf { it.exists() } ?: return emptyMap()
    return Json.decodeFromString<Map<String, String>>(file.readText()).mapKeys { it.key.toLong() }
        .also { log("${it.size} artist gender overrides") }
}

/** Hand-made first release dates (Discogs release id → `YYYY`, `YYYY-MM` or `YYYY-MM-DD`) for what MusicBrainz and Discogs get wrong or don't know. */
private fun readOriginalDates(): Map<Long, String> {
    val file = File("tools/original-dates.json").takeIf { it.exists() } ?: return emptyMap()
    return Json.decodeFromString<Map<String, String>>(file.readText()).mapKeys { it.key.toLong() }
        .also { log("${it.size} original date overrides") }
}

/**
 * The credits MusicBrainz has for every release of the collection: per release, the release group of its master (cached by `originals`),
 * the list of its editions and the best edition with the recordings' and works' relationships: two requests, resumable (everything is
 * cached under `musicbrainz/`). `--only=<releaseId>,…` tries some releases; `--catalog` takes the releases from the existing catalog.json instead of a CSV (then `enrich-catalog` merges the cache into it in place). Report: `tools/cache/musicbrainz/credits-report.txt`;
 * `build` merges what is cached (see CreditMerge).
 */
private fun fetchCredits(ids: List<Long>, discogs: DiscogsClient, brainz: MusicBrainzClient, cache: File) {
    val unlinked = mutableListOf<String>()
    val mismatch = mutableListOf<String>()
    var linked = 0
    val started = System.currentTimeMillis()
    ids.forEachIndexed { index, id ->
        // One line every 20 releases: where we are, how long it took, how long it may still take, how many were linked so far.
        if (index % 20 == 0 && index > 0) {
            val minutes = (System.currentTimeMillis() - started) / 60_000.0
            val left = minutes / index * (ids.size - index)
            log("[credits] $index/${ids.size} (${index * 100 / ids.size}%) · ${"%.0f".format(minutes)} min · ~${"%.0f".format(left)} min left · linked $linked, not linked ${unlinked.size}")
        }
        val release = parse(discogs.get("release", id)) ?: return@forEachIndexed
        val label = "$id ${release.str("title")}"
        val mb = mbReleaseFor(release, cache, brainz)
        if (mb == null) {
            unlinked += label
        } else {
            linked++
            val discogsTracks = release.array("tracklist").count { it.obj()?.str("type_") == "track" }
            if (mb.tracks.size != discogsTracks) mismatch += "$label: ${mb.tracks.size} tracks on MusicBrainz, $discogsTracks on Discogs"
        }
    }
    val report = buildString {
        appendLine("Releases: ${ids.size}, with MusicBrainz credits: $linked, not linked: ${unlinked.size}")
        appendLine("Different number of tracks (${mismatch.size}; matched by position/title, skipped when too few agree):"); mismatch.forEach { appendLine("  $it") }
        appendLine("Not linked (${unlinked.size}):"); unlinked.forEach { appendLine("  $it") }
    }
    File(cache, "musicbrainz/credits-report.txt").apply { parentFile.mkdirs() }.writeText(report)
    log("Credits report in tools/cache/musicbrainz/credits-report.txt\n${report.lineSequence().first()}")
}

/** First release date of a master as MusicBrainz says it (cached `<masterId>.rg`); null when not linked or never asked. */
internal fun cachedBrainzDate(cache: File, masterId: Long): String? =
    File(cache, "musicbrainz/$masterId.rg.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }
        ?.let(::parse)?.let(MusicBrainz::firstReleaseDate)

/**
 * The first release of every master of the collection: one MusicBrainz request each (the release group linked to the
 * Discogs master, resumable), and the `released` of the master's main release from Discogs only where MusicBrainz
 * gives no day. Records without master keep what their own release says. Report: `tools/cache/musicbrainz/originals-report.txt`.
 */
private fun fetchOriginals(rows: List<Map<String, String>>, discogs: DiscogsClient, brainz: MusicBrainzClient, cache: File) {
    val releases = releaseIds(rows).mapNotNull { id -> parse(discogs.get("release", id))?.let { id to it } }
    val masters = releases.mapNotNull { (_, r) -> r.long("master_id")?.takeIf { it > 0 } }.distinct()
    var linked = 0
    var mainFetched = 0
    masters.forEachIndexed { index, id ->
        if (!brainz.isCached("$id.rg")) log("master ${index + 1}/${masters.size}: $id")
        brainz.releaseGroup(id)
        val date = cachedBrainzDate(cache, id)
        if (date != null) linked++
        if (date == null || date.length < 10) {
            val main = parse(discogs.get("master", id))?.long("main_release")?.takeIf { it > 0 } ?: return@forEachIndexed
            if (!discogs.isCached("release", main)) mainFetched++
            discogs.get("release", main)
        }
    }
    val lines = mutableListOf<String>()
    val byPrecision = mutableMapOf("day" to 0, "month" to 0, "year" to 0)
    releases.forEach { (id, release) ->
        val master = release.long("master_id")?.takeIf { it > 0 }
        val main = master?.let { parse(discogs.get("master", it))?.long("main_release") }?.let { parse(discogs.get("release", it))?.str("released") }
        val year = release.int("year")?.takeIf { it > 0 }
        val masterYear = master?.let { parse(discogs.get("master", it))?.int("year") }?.takeIf { it > 0 }
        val resolved = OriginalRelease.resolve(masterYear?.let { if (year != null) minOf(it, year) else it } ?: year, release.str("released"), master?.let { cachedBrainzDate(cache, it) }, main)
        val precision = when (resolved?.length) { 10 -> "day"; 7 -> "month"; else -> "year" }
        byPrecision[precision] = byPrecision.getValue(precision) + 1
        if (resolved != null && resolved.length < 10) lines += "$id ${release.str("title")} ($resolved)"
    }
    val report = buildString {
        appendLine("Masters: ${masters.size}, linked on MusicBrainz: $linked, main releases fetched from Discogs: $mainFetched")
        appendLine("Releases by precision of the first release date: $byPrecision")
        appendLine("Without a day (${lines.size}), fix by hand in tools/original-dates.json if worth it:"); lines.forEach { appendLine("  $it") }
    }
    File(cache, "musicbrainz/originals-report.txt").apply { parentFile.mkdirs() }.writeText(report)
    log("Originals report in tools/cache/musicbrainz/originals-report.txt\n${report.lineSequence().take(2).joinToString("\n")}")
}

/** The MusicBrainz artist picked from the cached search of a Discogs artist (null when never searched or no good match). */
internal fun cachedBrainzMatch(cache: File, id: Long, name: String, origin: ArtistOrigin?): MusicBrainz.Match? {
    // An artist with an alias is looked up under it ("Wovenhand"), not under its Discogs name.
    val searched = origin?.search ?: name
    val file = File(cache, "musicbrainz/${if (origin?.search != null) "$id.alias" else "$id"}.json")
    val response = file.takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() } ?: return null
    return MusicBrainz.pick(searched, parse(response) ?: return null)
}

/** The gender of every member of a band from the cached members and gender searches (one char per member, `?` = unknown); "" without members. */
internal fun readMemberGenders(cache: File, id: Long): String {
    val members = File(cache, "musicbrainz/$id.members.json").takeIf { it.exists() }?.readText()?.let(::parse)?.let(MusicBrainz::memberIds).orEmpty()
    if (members.isEmpty()) return ""
    val known = members.chunked(MusicBrainz.IDS_PER_SEARCH).flatMapIndexed { index, _ ->
        val file = File(cache, "musicbrainz/$id.membergenders.$index.json")
        file.takeIf { it.exists() }?.readText()?.let(::parse)?.let(MusicBrainz::genders).orEmpty().entries
    }.associate { it.key to it.value }
    return MusicBrainz.memberGenders(members, known)
}

/** Main artists of the collection (id → Discogs name), the only ones the app shows a nationality for. */
internal fun mainArtists(rows: List<Map<String, String>>, client: DiscogsClient): Map<Long, String> =
    releaseIds(rows).flatMap { id -> parse(client.get("release", id))?.array("artists").orEmpty().mapNotNull { it.obj() } }
        .mapNotNull { a -> a.long("id")?.takeIf { it !in IGNORED_ARTISTS }?.let { id -> id to a.str("name").orEmpty() } }
        .distinctBy { it.first }
        .map { (id, fallback) -> id to (parse(client.get("artist", id))?.let { DiscogsMapper().artist(id, it, null).name } ?: fallback) }
        .filter { it.second.isNotBlank() && !it.second.startsWith("Various") }
        .toMap()

/**
 * Looks every main artist up on MusicBrainz (one search each, ~1 s apart, resumable) and prints what needs a hand-made
 * answer in `tools/artist-countries.json`: names nobody matched, homonyms (the pick is a guess) and artists without a country.
 */
private fun fetchCountries(rows: List<Map<String, String>>, discogs: DiscogsClient, brainz: MusicBrainzClient, cache: File) {
    val artists = mainArtists(rows, discogs)
    val overrides = readArtistCountries()
    val origins = readArtistOrigins()
    val none = mutableListOf<String>()
    val homonyms = mutableListOf<String>()
    val noCountry = mutableListOf<String>()
    artists.entries.forEachIndexed { index, (id, name) ->
        if (!brainz.isCached("$id")) log("artist ${index + 1}/${artists.size}: $name")
        val match = brainz.search("$id", name)?.let { body -> parse(body)?.let { MusicBrainz.pick(name, it) } }
        // The alias search is only for the artists that have one (cached apart, under `<id>.alias`).
        origins[id]?.search?.let { alias -> brainz.search("$id.alias", alias) }
        when {
            id in overrides || id in origins -> Unit
            match == null -> none += "$id $name"
            match.exactMatches > 1 -> homonyms += "$id $name -> ${match.country ?: "?"} (${match.name}${match.disambiguation?.let { ", $it" }.orEmpty()})"
            match.country == null -> noCountry += "$id $name (${match.name})"
        }
    }
    val report = buildString {
        appendLine("No MusicBrainz match (${none.size}):"); none.forEach { appendLine("  $it") }
        appendLine("Homonyms, check the pick (${homonyms.size}):"); homonyms.forEach { appendLine("  $it") }
        appendLine("Matched without a country (${noCountry.size}):"); noCountry.forEach { appendLine("  $it") }
    }
    File(cache, "musicbrainz/report.txt").apply { parentFile.mkdirs() }.writeText(report)
    log("Countries: ${artists.size} artists; report in tools/cache/musicbrainz/report.txt\n$report")
}

/**
 * For every band among the main artists (MusicBrainz says "Group"): its members, then their genders, two requests
 * each, resumable. Prints what needs a hand-made answer in `tools/artist-genders.json`: people without a gender, bands
 * whose members are mostly unknown.
 */
private fun fetchGenders(rows: List<Map<String, String>>, discogs: DiscogsClient, brainz: MusicBrainzClient, cache: File) {
    val artists = mainArtists(rows, discogs)
    val overrides = readArtistGenders()
    val origins = readArtistOrigins()
    val noGender = mutableListOf<String>()
    val noMembers = mutableListOf<String>()
    val fewKnown = mutableListOf<String>()
    var bands = 0
    artists.entries.forEachIndexed { index, (id, name) ->
        val match = cachedBrainzMatch(cache, id, name, origins[id]) ?: return@forEachIndexed
        if (id in overrides) return@forEachIndexed
        when (match.type) {
            "Person" -> if (match.gender == null) noGender += "$id $name (${match.name})"
            "Group" -> {
                bands++
                if (!brainz.isCached("$id.members")) log("band ${index + 1}/${artists.size}: $name")
                val members = brainz.get("$id.members", MusicBrainz.lookupUrl(match.id))?.let(::parse)?.let(MusicBrainz::memberIds).orEmpty()
                members.chunked(MusicBrainz.IDS_PER_SEARCH).forEachIndexed { chunk, ids ->
                    brainz.get("$id.membergenders.$chunk", MusicBrainz.searchByIdsUrl(ids))
                }
                val genders = readMemberGenders(cache, id)
                when {
                    genders.isEmpty() -> noMembers += "$id $name (${match.name})"
                    genders.count { it != '?' } * 3 < genders.length * 2 -> fewKnown += "$id $name: $genders"
                }
            }
        }
    }
    val report = buildString {
        appendLine("People without a gender (${noGender.size}):"); noGender.forEach { appendLine("  $it") }
        appendLine("Bands without members on MusicBrainz (${noMembers.size}):"); noMembers.forEach { appendLine("  $it") }
        appendLine("Bands with fewer than 2/3 of the members known (${fewKnown.size}):"); fewKnown.forEach { appendLine("  $it") }
    }
    File(cache, "musicbrainz/gender-report.txt").apply { parentFile.mkdirs() }.writeText(report)
    log("Genders: ${artists.size} artists, $bands bands; report in tools/cache/musicbrainz/gender-report.txt\n$report")
}
