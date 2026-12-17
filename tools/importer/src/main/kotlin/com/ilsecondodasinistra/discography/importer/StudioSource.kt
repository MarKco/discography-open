package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.LyricsChoice
import com.ilsecondodasinistra.discography.core.catalog.LyricsMatch
import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import com.ilsecondodasinistra.discography.core.model.LiveState
import java.io.File
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val studioSerializer = MapSerializer(Long.serializer(), MapSerializer(String.serializer(), TrackLyrics.serializer()))

private fun plainOf(t: TrackLyrics): String? =
    (t.text ?: t.lrc?.lines()?.joinToString("\n") { it.replace(Regex("^(\\s*\\[[^\\]]*])+\\s*"), "") })?.trim()?.takeIf { it.length >= 20 }

/**
 * The lyrics of the studio version for the tracks of **live records** that are still without: the same artist's song, found (1) in another record of the collection that
 * shares a main artist and already has the text, else (2) on LRCLIB by title for **each** main artist of the record (a record credited "The KT Fellowship, Kate Bush" is
 * Kate Bush's), whatever the length. Plain text flagged `other` (the words of a song are usually the same on stage), never of another artist: the artist must be one
 * of the record's. Decisions in `tools/cache/studio/matches.json`; `tools/cache/lyrics/studio-report.txt` lists every track and where its text came from.
 * Run after `lyrics` (it reads the folder to know what is missing and to look for texts of the same artist).
 */
internal fun fetchStudioLyrics(output: File, cache: File) {
    val client = LrclibClient(File(cache, "lyrics"))
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    val serializer = MapSerializer(String.serializer(), TrackLyrics.serializer())
    val json = Json { ignoreUnknownKeys = true }
    val lyrics = records.associate { r -> r.releaseId to (File(output, "lyrics/${r.releaseId}.json").takeIf { it.exists() }?.let { json.decodeFromString(serializer, it.readText()) }.orEmpty()) }
    fun artistsOf(r: com.ilsecondodasinistra.discography.core.catalog.RecordDto) =
        r.artists.map { it.name }.filter { it.isNotBlank() && !it.startsWith("Various", true) && !it.startsWith("Friends of", true) }
    val byTitle = HashMap<String, MutableList<Triple<com.ilsecondodasinistra.discography.core.catalog.RecordDto, String, TrackLyrics>>>()
    records.forEach { r -> lyrics.getValue(r.releaseId).forEach { (pos, t) -> if (!t.instrumental && plainOf(t) != null) r.tracklist.firstOrNull { it.position == pos }?.let { byTitle.getOrPut(LyricsMatch.normalize(it.title)) { mutableListOf() } += Triple(r, pos, t) } } }
    val matches = sortedMapOf<Long, MutableMap<String, TrackLyrics>>()
    val report = mutableListOf<String>()
    var own = 0; var online = 0; var tracks = 0
    records.filter { it.live == LiveState.Live || it.live == LiveState.Partial }.forEach { r ->
        val artists = artistsOf(r)
        if (artists.isEmpty()) return@forEach
        val names = artists.map { LyricsMatch.normalizeArtist(it) }.toSet()
        r.tracklist.filter { it.type == "track" && it.title.isNotBlank() && it.position !in lyrics.getValue(r.releaseId) }.forEach { t ->
            tracks++
            val label = "${r.artistsDisplay} – ${r.title} · ${t.position} ${t.title}"
            // (1) the same artist's other records of the collection
            val key = LyricsMatch.normalize(t.title)
            val ownHit = byTitle[key].orEmpty().filter { (o, _, _) -> o.releaseId != r.releaseId && artistsOf(o).any { LyricsMatch.normalizeArtist(it) in names } }
                .sortedWith(compareBy({ it.first.live != LiveState.None }, { it.third.other }))
                .firstOrNull()
            if (ownHit != null) {
                matches.getOrPut(r.releaseId) { linkedMapOf() }[t.position] = TrackLyrics(text = plainOf(ownHit.third), other = true, title = t.title, site = "studio")
                report += "$label  <-  disco della collezione: ${ownHit.first.artistsDisplay} – ${ownHit.first.title} · ${ownHit.second}"
                own++; return@forEach
            }
            // (2) LRCLIB, each artist of the record, any length
            for (artist in artists.flatMap(LyricsMatch::artistVariants).distinct()) {
                val hits = client.search(artist, t.title) ?: continue
                val choice = LyricsMatch.choose(hits, artist, t.title, null, null)
                val lyric = (choice as? LyricsChoice.Found)?.let { LyricsMatch.toPlainLyrics(it) } ?: continue
                matches.getOrPut(r.releaseId) { linkedMapOf() }[t.position] = lyric.copy(title = t.title, site = "studio")
                report += "$label  <-  LRCLIB #${lyric.source} ($artist)"
                online++; return@forEach
            }
            report += "$label  <-  (non trovato)"
        }
    }
    File(cache, "studio/matches.json").apply { parentFile.mkdirs() }.writeAtomically(Json { encodeDefaults = false; explicitNulls = false }.encodeToString(studioSerializer, matches))
    File(cache, "lyrics/studio-report.txt").writeText("Dischi dal vivo: $tracks brani senza testo; trovati nei tuoi dischi $own, su LRCLIB $online\n\n" + report.joinToString("\n"))
    log("studio: $tracks tracks of live records without lyrics: $own from the artist's other records, $online from LRCLIB. Report in tools/cache/lyrics/studio-report.txt. Now run `lyrics` to merge them.")
}

/** What [fetchStudioLyrics] decided, by release id and position (empty when it never ran). */
internal fun readStudioMatches(cache: File): Map<Long, Map<String, TrackLyrics>> {
    val file = File(cache, "studio/matches.json").takeIf { it.exists() } ?: return emptyMap()
    return Json { ignoreUnknownKeys = true }.decodeFromString(studioSerializer, file.readText())
}
