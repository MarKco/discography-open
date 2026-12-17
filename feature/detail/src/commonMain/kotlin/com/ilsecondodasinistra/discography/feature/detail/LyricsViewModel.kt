package com.ilsecondodasinistra.discography.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.LyricsRepository
import com.ilsecondodasinistra.discography.core.data.NotesRepository
import com.ilsecondodasinistra.discography.core.data.TranslationRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.model.SongLyrics
import com.ilsecondodasinistra.discography.core.model.SongNote
import com.ilsecondodasinistra.discography.core.model.TrackTranslation
import com.ilsecondodasinistra.discography.core.model.TrackType
import com.ilsecondodasinistra.discography.core.model.clampLyricsFontStep
import com.ilsecondodasinistra.discography.core.model.lyricsOffsetKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A track of the record with its lyrics ([lyrics] null = none). */
data class LyricsTrack(val position: String, val title: String, val lyrics: SongLyrics?)

sealed interface LyricsUiState {
    data object Loading : LyricsUiState
    data object NotFound : LyricsUiState
    data class Ready(
        val releaseId: Long,
        val title: String,
        val artist: String,
        val tracks: List<LyricsTrack>,
        val fontStep: Int,
        val offsets: Map<String, Int>,
        /** Track position → the Genius notes of that track. */
        val notes: Map<String, List<SongNote>> = emptyMap(),
        /** Track position → the Italian translations laid over its lyrics, one per translator (only the tracks that have some). */
        val translations: Map<String, List<TrackTranslation>> = emptyMap(),
        /** Step of the font of the translation. */
        val translationFontStep: Int = fontStep,
    ) : LyricsUiState
}

class LyricsViewModel(
    private val recordKey: String,
    repository: CollectionRepository,
    private val lyrics: LyricsRepository,
    private val preferences: UserPreferencesRepository,
    private val notes: NotesRepository,
    private val translations: TranslationRepository,
) : ViewModel() {

    val uiState: StateFlow<LyricsUiState> = combine(repository.observeRecord(recordKey), preferences.preferences) { record, prefs ->
        if (record == null) return@combine LyricsUiState.NotFound
        val byPosition = lyrics.of(record.summary.releaseId)
        LyricsUiState.Ready(
            releaseId = record.summary.releaseId,
            title = record.summary.title,
            artist = record.summary.artist,
            tracks = record.tracklist.filter { it.type == TrackType.Track }.map { LyricsTrack(it.position, it.title, byPosition[it.position]) },
            fontStep = prefs.lyricsFontStep,
            translationFontStep = prefs.lyricsTranslationFontStep,
            offsets = prefs.lyricsOffsets,
            notes = notes.of(record.summary.releaseId),
            translations = translations.of(record.summary.releaseId),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LyricsUiState.Loading)

    fun setFontStep(step: Int) {
        viewModelScope.launch { preferences.setLyricsFontStep(clampLyricsFontStep(step)) }
    }

    fun setTranslationFontStep(step: Int) {
        viewModelScope.launch { preferences.setLyricsTranslationFontStep(clampLyricsFontStep(step)) }
    }

    /** Remembers how far the lyrics of this track are shifted (0 forgets it). */
    fun setOffset(releaseId: Long, position: String, offsetMs: Int) {
        viewModelScope.launch { preferences.setLyricsOffset(lyricsOffsetKey(releaseId, position), offsetMs) }
    }
}
