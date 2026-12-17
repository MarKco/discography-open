package com.ilsecondodasinistra.discography

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.RecordQuery
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingController
import com.ilsecondodasinistra.discography.core.data.listening.RecordPosition
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionEntry
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionHistory
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionOutcome
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionPhase
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionResult
import com.ilsecondodasinistra.discography.core.data.recognition.SongRecognizer
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.Record
import com.ilsecondodasinistra.discography.core.model.SongDecision
import com.ilsecondodasinistra.discography.core.model.Track
import com.ilsecondodasinistra.discography.core.ui.RecognitionActions
import com.ilsecondodasinistra.discography.core.ui.RecognitionChoice
import com.ilsecondodasinistra.discography.core.ui.RecognitionNotice
import com.ilsecondodasinistra.discography.core.ui.RecognitionState
import com.ilsecondodasinistra.discography.core.ui.RecognitionUi
import com.ilsecondodasinistra.discography.core.ui.RecognizedSongUi
import com.ilsecondodasinistra.shazam.RecognizedSong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * "Riconosci il disco", app-wide (`LocalRecognition`): listens, finds the song, and puts the matching record of the collection on the turntable, replacing the one
 * that was playing; asks which record when the song is on several, whether to put on the whole record or only the side when the song is on a later side, and lets the
 * user pick the record by hand when nothing matched. The last record put on can be taken back. Every recognition is kept in [RecognitionHistory].
 */
class RecognitionViewModel(
    private val recognizer: SongRecognizer,
    private val repository: CollectionRepository,
    private val controller: NowPlayingController,
    private val history: RecognitionHistory,
) : ViewModel(), RecognitionActions {
    private val state = MutableStateFlow<RecognitionState>(RecognitionState.Idle)

    val ui: StateFlow<RecognitionUi> = state.map { RecognitionUi(it, this) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, RecognitionUi(actions = this))

    private var job: Job? = null

    /** What Shazam heard, with how far into the song the record was. */
    private class Heard(val song: RecognizedSong, val positionMs: Long?)

    /** A record waiting for the answer "whole record or only this side?". */
    private class PendingSide(val record: Record, val track: Track)

    private var heard: Heard? = null
    private var pendingSide: PendingSide? = null
    private var replaced: NowPlayingController.Replaced? = null
    private var lastPlayedAt: Long = 0
    private var summaries: List<RecordSummary> = emptyList()

    override fun start(preferredReleaseId: Long?) {
        if (job?.isActive == true) return
        heard = null
        pendingSide = null
        job = viewModelScope.launch {
            try {
                val outcome = recognizer.recognize(preferredReleaseId) { phase ->
                    state.value = when (phase) {
                        is RecognitionPhase.Listening -> RecognitionState.Listening(phase.progress, phase.attempt)
                        RecognitionPhase.Identifying -> RecognitionState.Identifying
                    }
                }
                state.value = when (outcome) {
                    is RecognitionOutcome.Found -> found(outcome)
                    RecognitionOutcome.NotRecognized -> {
                        log(RecognitionResult.NotRecognized)
                        RecognitionState.Notice(RecognitionNotice.NotRecognized)
                    }
                    is RecognitionOutcome.RateLimited -> {
                        log(RecognitionResult.RateLimited, detail = outcome.retryAfterSeconds?.let { "HTTP 429, Shazam chiede di aspettare $it s" } ?: "HTTP 429")
                        RecognitionState.Notice(RecognitionNotice.RateLimited, retryAfterSeconds = outcome.retryAfterSeconds)
                    }
                    is RecognitionOutcome.Unreachable -> {
                        log(RecognitionResult.Unreachable, detail = outcome.message)
                        RecognitionState.Notice(RecognitionNotice.Unreachable)
                    }
                    is RecognitionOutcome.NoMicrophone -> RecognitionState.Notice(RecognitionNotice.NoMicrophone)
                }
            } catch (e: CancellationException) {
                state.value = RecognitionState.Idle
                throw e
            }
        }
    }

    override suspend fun summaryOf(instanceKey: String): RecordSummary? =
        repository.observeSummaries().first().firstOrNull { it.key == instanceKey }

    private suspend fun found(outcome: RecognitionOutcome.Found): RecognitionState {
        heard = Heard(outcome.song, outcome.songPositionMs)
        return when (val decision = outcome.decision) {
            SongDecision.NotInCollection -> {
                log(RecognitionResult.NotInCollection)
                RecognitionState.Notice(RecognitionNotice.NotInCollection, shown())
            }
            is SongDecision.Single -> begin(decision.match.record.key, decision.match.trackTitle)
            is SongDecision.Choose -> RecognitionState.Choose(
                shown() ?: outcome.song.let { RecognizedSongUi(it.title, it.artist, it.album, it.released) },
                decision.matches.map { RecognitionChoice(it.record, it.trackTitle, it.sameAlbum) },
            )
        }
    }

    /** The record is settled: put it on, or ask about the side first when the song is on a later one. */
    private suspend fun begin(recordKey: String, trackTitle: String?): RecognitionState {
        val record = repository.observeRecord(recordKey).first() ?: return RecognitionState.Notice(RecognitionNotice.NotInCollection, shown())
        val song = heard?.song
        val track = song?.let { RecordPosition.trackOf(record, it.title) } ?: trackTitle?.let { RecordPosition.trackOf(record, it) }
        if (track != null && RecordPosition.isLaterSide(record, track)) {
            pendingSide = PendingSide(record, track)
            return RecognitionState.AskSide(shown() ?: RecognizedSongUi(track.title, record.summary.artist, record.summary.title, null), record.summary, RecordPosition.sideLabel(track))
        }
        return put(record, track, wholeRecord = true)
    }

    private suspend fun put(record: Record, track: Track?, wholeRecord: Boolean): RecognitionState {
        val sameRecord = controller.current()?.releaseId == record.summary.releaseId
        replaced = null
        // The record already on the platter stays as it is: only a different one is put on.
        if (!sameRecord) {
            val session = track?.let { RecordPosition.sideSession(record, it, heard?.positionMs, wholeRecord) }
            replaced = if (session != null) controller.play(record, elapsedMs = session.elapsedMs, side = session, recognized = true) else controller.play(record, recognized = true)
        }
        log(RecognitionResult.Played, record)
        return RecognitionState.Started(shown(), record.summary, undoable = replaced != null)
    }

    override fun choose(choice: RecognitionChoice) {
        viewModelScope.launch { state.value = begin(choice.record.key, choice.trackTitle.takeIf { it.isNotBlank() }) }
    }

    override fun chooseSide(wholeRecord: Boolean) {
        val pending = pendingSide ?: return
        pendingSide = null
        viewModelScope.launch { state.value = put(pending.record, pending.track, wholeRecord) }
    }

    override fun pickManually() {
        viewModelScope.launch {
            summaries = repository.observeSummaries().first()
            state.value = RecognitionState.Pick(shown(), "", emptyList())
        }
    }

    override fun search(query: String) {
        val results = if (query.isBlank()) emptyList() else summaries
            .filter { RecordQuery.matchesText(it.searchText, query) }
            .distinctBy { it.releaseId }
            .take(MAX_RESULTS)
            .map { RecognitionChoice(it, heard?.song?.title.orEmpty(), sameAlbum = false) }
        state.value = RecognitionState.Pick(shown(), query, results)
    }

    override fun undo() {
        val taken = replaced ?: return
        replaced = null
        viewModelScope.launch {
            controller.undo(taken)
            history.remove(lastPlayedAt)
            state.value = RecognitionState.Idle
        }
    }

    override fun cancel() {
        job?.cancel()
        job = null
        state.value = RecognitionState.Idle
    }

    override fun microphoneDenied() {
        state.value = RecognitionState.Notice(RecognitionNotice.NoMicrophone)
    }

    override fun dismiss() {
        pendingSide = null
        if (job?.isActive != true) state.value = RecognitionState.Idle
    }

    private fun shown(): RecognizedSongUi? = heard?.song?.let { RecognizedSongUi(it.title, it.artist, it.album, it.released) }

    private suspend fun log(result: RecognitionResult, record: Record? = null, detail: String? = null) {
        val at = System.currentTimeMillis()
        if (result == RecognitionResult.Played) lastPlayedAt = at
        val song = heard?.song
        history.add(
            RecognitionEntry(
                at = at,
                result = result,
                title = song?.title.orEmpty(),
                artist = song?.artist.orEmpty(),
                album = song?.album,
                recordKey = record?.summary?.key,
                recordTitle = record?.summary?.title,
                detail = detail,
            ),
        )
    }

    private companion object {
        const val MAX_RESULTS = 30
    }
}
