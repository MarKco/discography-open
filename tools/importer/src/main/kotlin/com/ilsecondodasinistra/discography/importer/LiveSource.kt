package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.LiveDetector
import com.ilsecondodasinistra.discography.core.catalog.MusicBrainzCredits
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.model.LiveState
import java.io.File
import kotlinx.serialization.json.Json

/**
 * The secondary types ("Live", "Compilation"…) MusicBrainz gives to the release group of a Discogs master, read from the caches only:
 * `<masterId>.rg` names the group, then `<groupId>.releases` (written by `credits`) or `<groupId>.rgtype` (written by `live`) carry the types.
 * Null = MusicBrainz doesn't know this record (no master, not linked) or the types were never asked.
 */
internal fun cachedBrainzLiveTypes(cache: File, masterId: Long?): List<String>? {
    if (masterId == null || masterId <= 0) return null
    fun read(key: String) = File(cache, "musicbrainz/$key.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }?.let(::parse)
    val group = read("$masterId.rg")?.let(MusicBrainzCredits::groupId) ?: return null
    return (read("$group.releases") ?: read("$group.rgtype"))?.let(MusicBrainzCredits::secondaryTypes)
}

/** The words of a record that [LiveDetector.fromHeuristic] looks at. */
internal fun RecordDto.liveByWords(): LiveState =
    LiveDetector.fromHeuristic(title, releaseNotes, tracklist.filter { it.type == "track" }.map { it.title })

/** Override > MusicBrainz > words, for one record (see [LiveDetector.resolve]). */
internal fun liveFor(record: RecordDto, cache: File, overrides: Map<Long, LiveState>): LiveState =
    LiveDetector.resolve(overrides[record.releaseId], cachedBrainzLiveTypes(cache, record.masterId), record.liveByWords())

/** Hand-made states (Discogs release id → "Live", "Partial" or "None") for what MusicBrainz and the words get wrong. */
internal fun readLiveOverrides(): Map<Long, LiveState> {
    val file = File("tools/live-overrides.json").takeIf { it.exists() } ?: return emptyMap()
    return Json.decodeFromString<Map<String, String>>(file.readText()).entries.associate { (id, name) ->
        id.toLong() to (LiveState.entries.firstOrNull { it.name == name } ?: error("live-overrides.json: '$name' for $id is not Live, Partial or None"))
    }.also { log("${it.size} live overrides") }
}

/**
 * Asks MusicBrainz for the type of the release group of every master of the catalog that the caches don't cover (one request each,
 * cached as `<groupId>.rgtype`, resumable), and writes `tools/cache/musicbrainz/live-report.txt`: where MusicBrainz and the words disagree
 * and what MusicBrainz doesn't know, to be settled by hand in `tools/live-overrides.json`.
 */
internal fun fetchLive(output: File, brainz: MusicBrainzClient, cache: File, overrides: Map<Long, LiveState>) {
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    val masters = records.mapNotNull { it.masterId?.takeIf { id -> id > 0 } }.distinct()
    var asked = 0
    masters.forEachIndexed { index, master ->
        if (!brainz.isCached("$master.rg")) log("master ${index + 1}/${masters.size}: $master (group)")
        brainz.releaseGroup(master)
        val group = File(cache, "musicbrainz/$master.rg.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }?.let(::parse)?.let(MusicBrainzCredits::groupId) ?: return@forEachIndexed
        if (!brainz.isCached("$group.releases") && !brainz.isCached("$group.rgtype")) {
            asked++
            log("master ${index + 1}/${masters.size}: $master (types of $group)")
            brainz.get("$group.rgtype", MusicBrainzCredits.releaseGroupUrl(group))
        }
    }
    val disagree = mutableListOf<String>()
    val unknown = mutableListOf<String>()
    var live = 0
    records.forEach { r ->
        val types = cachedBrainzLiveTypes(cache, r.masterId)
        val words = r.liveByWords()
        val label = "${r.releaseId} ${r.artistsDisplay} – ${r.title}"
        val result = liveFor(r, cache, overrides)
        if (result == LiveState.Live) live++
        when {
            types == null -> unknown += "$label (words: $words${overrides[r.releaseId]?.let { ", override: $it" }.orEmpty()})"
            LiveDetector.fromMusicBrainz(types) != words -> disagree += "$label (MusicBrainz: $types, words: $words${overrides[r.releaseId]?.let { ", override: $it" }.orEmpty()})"
        }
    }
    val report = buildString {
        appendLine("Releases: ${records.size}, masters: ${masters.size}, types asked now: $asked, live (override > MusicBrainz > words): $live")
        appendLine("MusicBrainz and the words disagree (${disagree.size}):"); disagree.forEach { appendLine("  $it") }
        appendLine("MusicBrainz doesn't know (${unknown.size}; the words decide):"); unknown.forEach { appendLine("  $it") }
    }
    File(cache, "musicbrainz/live-report.txt").apply { parentFile.mkdirs() }.writeText(report)
    log("Live report in tools/cache/musicbrainz/live-report.txt\n${report.lineSequence().first()}")
}

/** Sets `live` on every record from the caches and the overrides (idempotent: it is always recomputed, nothing else changes). */
internal fun applyLive(records: List<RecordDto>, cache: File, overrides: Map<Long, LiveState>): List<RecordDto> {
    var changed = 0
    val out = records.map { r ->
        val live = liveFor(r, cache, overrides)
        if (live == r.live) r else { changed++; r.copy(live = live) }
    }
    log("Live: $changed records changed, ${out.count { it.live == LiveState.Live }} live, ${out.count { it.live == LiveState.Partial }} partly live")
    return out
}
