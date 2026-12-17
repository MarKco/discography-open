package com.ilsecondodasinistra.discography.core.data.songtexts

import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import com.ilsecondodasinistra.discography.core.catalog.TrackNote
import com.ilsecondodasinistra.discography.core.data.CatalogAssets
import com.ilsecondodasinistra.discography.core.data.LyricsRepository
import com.ilsecondodasinistra.discography.core.data.NotesRepository
import com.ilsecondodasinistra.discography.core.data.TranslationRepository
import com.ilsecondodasinistra.discography.core.catalog.TrackTranslationDto
import com.ilsecondodasinistra.discography.core.database.AddedRecordDao
import com.ilsecondodasinistra.discography.core.database.AddedSongTextDao
import com.ilsecondodasinistra.discography.core.database.AddedSongTextEntity
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Lyrics and notes of the releases added from the app (the catalog ships its own files, these have none): downloaded in the background by the maintenance job, kept in
 * `added_song_texts` and read by [LyricsRepository] / [NotesRepository] when the assets have nothing. A release the catalog already has files for is left alone.
 */
internal class AddedSongTexts(
    private val added: AddedRecordDao,
    private val dao: AddedSongTextDao,
    private val assets: CatalogAssets,
    private val lyrics: LyricsRepository,
    private val notes: NotesRepository,
    private val fetcher: SongTextsFetcher,
    private val translations: TranslationRepository,
    private val finder: TranslationFinder,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val lyricsSerializer = MapSerializer(String.serializer(), TrackLyrics.serializer())
    private val translationsSerializer = MapSerializer(String.serializer(), TrackTranslationDto.serializer())
    private val notesSerializer = MapSerializer(String.serializer(), ListSerializer(TrackNote.serializer()))

    /** The releases (one record each) whose texts are still to ask: no row yet, or a source that did not answer. */
    private suspend fun pendingRecords(): List<Pair<RecordDto, AddedSongTextEntity?>> {
        val inCatalog = assets.lyricsReleaseIds().toSet()
        return added.all().map { json.decodeFromString<RecordDto>(it.recordJson) }.distinctBy { it.releaseId }
            .filter { it.releaseId !in inCatalog && askedTracks(it).isNotEmpty() }
            .map { it to dao.get(it.releaseId) }
            .filter { (_, row) -> row == null || !row.lyricsChecked || (fetcher.canAskNotes && !row.notesChecked) || !row.translationsChecked }
    }

    suspend fun pending(): Int = pendingRecords().size

    /** Asks for what is missing, one release at a time. Stops at the first source that cannot answer (the rest stays pending). Returns the number of releases that got something. */
    suspend fun lookUp(): Int {
        var stored = 0
        for ((record, existing) in pendingRecords()) {
            val tracks = askedTracks(record)
            var row = existing ?: AddedSongTextEntity(record.releaseId, "{}", "{}", lyricsChecked = false, notesChecked = false)
            if (!row.lyricsChecked) {
                val result = fetcher.lyrics(tracks) as? SongTextsResult.Done ?: return stored
                row = row.copy(lyricsJson = json.encodeToString(lyricsSerializer, result.value), lyricsChecked = true)
                dao.upsert(row)
                lyrics.changed(record.releaseId)
                if (result.value.isNotEmpty()) stored++
            }
            if (fetcher.canAskNotes && !row.notesChecked) {
                val result = fetcher.notes(tracks) as? SongTextsResult.Done ?: return stored
                row = row.copy(notesJson = json.encodeToString(notesSerializer, result.value), notesChecked = true)
                dao.upsert(row)
                notes.changed(record.releaseId)
            }
            if (!row.translationsChecked) {
                val found = finder.find(record, lyrics.of(record.releaseId)) ?: return stored
                row = row.copy(translationsJson = json.encodeToString(translationsSerializer, found), translationsChecked = true)
                dao.upsert(row)
                translations.changed(record.releaseId)
                lyrics.changed(record.releaseId)
                if (found.isNotEmpty()) stored++
            }
        }
        return stored
    }
}
