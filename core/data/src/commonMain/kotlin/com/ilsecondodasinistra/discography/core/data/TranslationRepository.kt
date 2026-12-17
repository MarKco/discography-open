package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.TrackTranslationDto
import com.ilsecondodasinistra.discography.core.database.AddedSongTextDao
import com.ilsecondodasinistra.discography.core.catalog.TranslationVersionDto
import com.ilsecondodasinistra.discography.core.model.TrackTranslation
import com.ilsecondodasinistra.discography.core.model.TranslationChunk
import com.ilsecondodasinistra.discography.core.model.TranslatorNote
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * The Italian translations that ship with the catalog (`catalog/translations/<releaseId>.json`, made from translation documents by
 * `tools/translations`): per release, track position → translation laid over the lyrics. Read on demand, the last few releases stay in memory.
 */
class TranslationRepository internal constructor(private val assets: CatalogAssets, private val downloaded: AddedSongTextDao) {
    private val mutex = Mutex()
    private val cache = LinkedHashMap<Long, Map<String, List<TrackTranslation>>>()

    /** Track position → the translations (one per translator, in the order of the file) of the tracks of [releaseId] that have some (empty for almost every release). */
    suspend fun of(releaseId: Long): Map<String, List<TrackTranslation>> = mutex.withLock {
        cache[releaseId]?.let { return it }
        val parsed = parseTranslations(translationText(assets, downloaded, releaseId)).mapValues { (_, dto) -> dto.versions.map { it.toModel() } }.filterValues { it.isNotEmpty() }
        cache[releaseId] = parsed
        if (cache.size > MAX_CACHED) cache.remove(cache.keys.first())
        parsed
    }

    /** Releases that have a translation: for the list's filter. */
    suspend fun releasesWithTranslations(): Set<Long> =
        (assets.translationReleaseIds() + downloaded.all().filter { it.translationsJson != "{}" }.map { it.releaseId }).toSet()

    /** The translations of [releaseId] were just stored (found for an added record): forget what was read. */
    suspend fun changed(releaseId: Long) {
        mutex.withLock { cache.remove(releaseId) }
    }

    private companion object {
        const val MAX_CACHED = 8
    }
}

private val translationJson = Json { ignoreUnknownKeys = true }
private val translationSerializer = MapSerializer(String.serializer(), TrackTranslationDto.serializer())

internal fun parseTranslations(text: String?): Map<String, TrackTranslationDto> =
    text?.let { runCatching { translationJson.decodeFromString(translationSerializer, it) }.getOrNull() }.orEmpty()

private fun TranslationVersionDto.toModel() = TrackTranslation(
    label = label,
    approximate = approximate,
    title = title,
    chunks = chunks.map { c -> TranslationChunk(c.from, c.n, c.it, c.notes.map { TranslatorNote(it.on, it.text) }) },
    notes = notes.map { TranslatorNote(it.on, it.text) },
)

/** The translations file of a release: the catalog's, else what was found for an added record. */
internal suspend fun translationText(assets: CatalogAssets, downloaded: AddedSongTextDao, releaseId: Long): String? =
    assets.translationJson(releaseId) ?: downloaded.get(releaseId)?.translationsJson?.takeIf { it != "{}" }
