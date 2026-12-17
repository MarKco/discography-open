package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.LyricsMatch
import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private val ovhSerializer = MapSerializer(Long.serializer(), MapSerializer(String.serializer(), TrackLyrics.serializer()))

private class OvhClient(private val dir: File) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build()
    private var last = 0L

    /** The answer of `api.lyrics.ovh/v1/<artist>/<title>` cached as [name]; "" = no lyrics; null = keeps failing. */
    fun get(name: String, artist: String, title: String): String? {
        val file = File(dir, name)
        if (file.exists()) return file.readText()
        fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8).replace("+", "%20")
        val url = "https://api.lyrics.ovh/v1/${enc(artist)}/${enc(title)}"
        repeat(3) { attempt ->
            val wait = 1_200 - (System.currentTimeMillis() - last)
            if (wait > 0) Thread.sleep(wait)
            last = System.currentTimeMillis()
            try {
                val r = http.send(
                    HttpRequest.newBuilder(URI(url)).header("User-Agent", "DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)").timeout(Duration.ofSeconds(45)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                when (r.statusCode()) {
                    200 -> return r.body().also { file.writeAtomically(it) }
                    404 -> return "".also { file.writeAtomically(it) }
                    429, in 500..599 -> Thread.sleep(5_000L * (attempt + 1))
                    else -> { log("  ! $url -> HTTP ${r.statusCode()}"); return null }
                }
            } catch (e: Exception) {
                Thread.sleep(3_000L * (attempt + 1))
            }
        }
        return null
    }
}

private fun key(artist: String, title: String) = MessageDigest.getInstance("SHA-1").digest("$artist|$title".toByteArray()).joinToString("") { "%02x".format(it) }.take(20)

/** The words of an answer: its first line "Paroles de la chanson … par …" (the service adds it to some) is dropped; null when there is no usable text. */
internal fun parseOvhLyrics(body: String): String? {
    if (body.isBlank()) return null
    val text = (runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull()?.get("lyrics")?.jsonPrimitive?.contentOrNull) ?: return null
    val lines = text.replace("\r\n", "\n").lines().toMutableList()
    if (lines.firstOrNull()?.startsWith("Paroles de la chanson", ignoreCase = true) == true) lines.removeAt(0)
    return lines.joinToString("\n") { it.trimEnd() }.replace(Regex("\n{3,}"), "\n\n").trim().takeIf { it.length >= 40 }
}

/**
 * Lyrics from api.lyrics.ovh for the tracks the other sources left empty: a public API with no `robots.txt` (the service exists to be called by programs),
 * one request every 1.2 s, answers cached under `tools/cache/ovh/`. Plain text only. The title as it is, then without its notes ([LyricsMatch.cleanTitle]
 * ways), the artist as written and in its variants; an answer got with a cleaned title is flagged as another version. Decisions in
 * `tools/cache/ovh/matches.json`, merged by [fetchLyrics] where the other sources are empty.
 */
internal fun fetchOvhLyrics(output: File, cache: File) {
    val client = OvhClient(File(cache, "ovh"))
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    val have = records.associate { r ->
        r.releaseId to (File(output, "lyrics/${r.releaseId}.json").takeIf { it.exists() }?.let { (Json.parseToJsonElement(it.readText()) as? JsonObject)?.keys }.orEmpty())
    }
    val missing = records.flatMap(::lyricsLines).filter { it.position !in have.getValue(it.release.releaseId) }
    log("lyrics-ovh: ${missing.size} tracks without lyrics")
    val matches = sortedMapOf<Long, MutableMap<String, TrackLyrics>>().also { m -> readOvhMatches(cache).forEach { (id, p) -> m[id] = p.toMutableMap() } }
    var strict = 0; var loose = 0
    missing.forEachIndexed { i, line ->
        if (matches[line.release.releaseId]?.containsKey(line.position) == true) return@forEachIndexed
        val cleaned = line.title.replace(Regex("""\s*[(\[].*?[)\]]"""), "").substringBefore(" - ").substringBefore(" / ").substringBefore(" = ").replace(Regex("""^\s*\d{1,2}\s*[.)]\s+"""), "").trim()
        val titles = listOf(line.title to false, cleaned to true).filter { !it.second || !LyricsMatch.hasPartNote(line.title) }.filter { it.first.length >= 3 }.distinctBy { it.first }
        val artists = LyricsMatch.artistVariants(line.artist)
        for ((title, isCleaned) in titles) for (artist in artists) {
            val body = client.get("${key(artist, title)}.json", artist, title) ?: continue
            val text = parseOvhLyrics(body) ?: continue
            matches.getOrPut(line.release.releaseId) { linkedMapOf() }[line.position] = TrackLyrics(text = text, other = isCleaned, title = line.title, site = "lyrics.ovh")
            if (isCleaned) loose++ else strict++
            return@forEachIndexed
        }
        if ((i + 1) % 100 == 0) log("  ${i + 1}/${missing.size}: $strict same title, $loose cleaned title")
    }
    File(cache, "ovh/matches.json").writeAtomically(Json { encodeDefaults = false; explicitNulls = false }.encodeToString(ovhSerializer, matches))
    log("lyrics-ovh: $strict with the same title, $loose with a cleaned title (flagged as another version), for ${matches.size} releases. Now run `lyrics` to merge them.")
}

/** What [fetchOvhLyrics] decided, by release id and position (empty when it never ran). */
internal fun readOvhMatches(cache: File): Map<Long, Map<String, TrackLyrics>> {
    val file = File(cache, "ovh/matches.json").takeIf { it.exists() } ?: return emptyMap()
    return Json { ignoreUnknownKeys = true }.decodeFromString(ovhSerializer, file.readText())
}
