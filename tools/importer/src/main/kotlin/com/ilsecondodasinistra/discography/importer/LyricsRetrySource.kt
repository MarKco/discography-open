package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.LyricsChoice
import com.ilsecondodasinistra.discography.core.catalog.LyricsMatch
import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import java.io.File
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val retrySerializer = MapSerializer(Long.serializer(), MapSerializer(String.serializer(), TrackLyrics.serializer()))

/**
 * A second, looser LRCLIB pass for the tracks the strict one ([fetchLyrics]) found nothing for: the title without notes, "Part 5:", a subtitle or the
 * second song of a medley ([LyricsMatch.cleanTitle]), the artist written in other ways ([LyricsMatch.artistVariants]) and a free text search.
 * Same cache as the strict pass (`tools/cache/lyrics`), so a repeated run asks nothing. A match found with the same strict title (only the artist
 * differed) keeps its times; one that needed the title cleaned is kept as plain text of another version. Decisions in `tools/cache/lyrics/retry.json`,
 * merged by [fetchLyrics] only where the strict pass left a track empty. Run `lyrics` first, then this, then `lyrics` again.
 */
internal fun fetchLyricsRetry(output: File, cache: File) {
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    val client = LrclibClient(File(cache, "lyrics"))
    val have = records.associate { r ->
        r.releaseId to File(output, "lyrics/${r.releaseId}.json").takeIf { it.exists() }?.let { Json.parseToJsonElement(it.readText()) as? kotlinx.serialization.json.JsonObject }?.keys.orEmpty()
    }
    val missing = records.flatMap(::lyricsLines).filter { it.position !in have.getValue(it.release.releaseId) }
    log("lyrics-retry: ${missing.size} tracks without lyrics")
    val matches = sortedMapOf<Long, MutableMap<String, TrackLyrics>>().also { m -> readRetryMatches(cache).forEach { (id, p) -> m[id] = p.toMutableMap() } }
    var strictKept = 0; var relaxedKept = 0
    missing.forEachIndexed { i, line ->
        if (matches[line.release.releaseId]?.containsKey(line.position) == true) return@forEachIndexed
        // The questions, most likely first; the ones already asked by the strict pass cost nothing (same cache key).
        val cleaned = line.title.replace(Regex("""\s*[(\[].*?[)\]]"""), "").substringBefore(" - ").substringBefore(" / ").replace(Regex("""^\s*\d{1,2}\s*[.)]\s+"""), "").trim()
        val titles = listOf(line.title, cleaned).filter { it.length >= 3 && (it == line.title || !LyricsMatch.hasPartNote(line.title)) }.distinct()
        val artists = LyricsMatch.artistVariants(line.artist)
        val queries = artists.flatMap { a -> titles.map { t -> client.search(a, t) to a } } + titles.mapNotNull { t -> client.searchFree("${artists.first()} $t")?.let { it to artists.first() } }
        for ((hits, artist) in queries) {
            hits ?: continue
            val (choice, relaxed) = LyricsMatch.chooseRelaxed(hits, artist, line.title, line.release.title, line.seconds)
            val lyrics = when {
                choice is LyricsChoice.Instrumental -> LyricsMatch.toLyrics(choice)
                choice !is LyricsChoice.Found && choice !is LyricsChoice.Dubious -> null
                relaxed -> LyricsMatch.toPlainLyrics(choice)
                else -> LyricsMatch.toLyrics(choice)
            } ?: continue
            matches.getOrPut(line.release.releaseId) { linkedMapOf() }[line.position] = lyrics.copy(title = line.title)
            if (relaxed) relaxedKept++ else strictKept++
            break
        }
        if ((i + 1) % 200 == 0) log("  ${i + 1}/${missing.size}: $strictKept same title, $relaxedKept loose")
    }
    File(cache, "lyrics/retry.json").writeAtomically(Json { encodeDefaults = false; explicitNulls = false }.encodeToString(retrySerializer, matches))
    log("lyrics-retry: $strictKept found with the same title, $relaxedKept with a cleaned title (plain text), for ${matches.size} releases. Now run `lyrics` to merge them.")
}

/** What [fetchLyricsRetry] decided, by release id and position (empty when it never ran). */
internal fun readRetryMatches(cache: File): Map<Long, Map<String, TrackLyrics>> {
    val file = File(cache, "lyrics/retry.json").takeIf { it.exists() } ?: return emptyMap()
    return Json { ignoreUnknownKeys = true }.decodeFromString(retrySerializer, file.readText())
}
