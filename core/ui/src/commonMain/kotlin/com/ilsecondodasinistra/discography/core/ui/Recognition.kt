package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import com.ilsecondodasinistra.discography.core.model.RecordSummary

/** The song Shazam recognised, as the screens show it. */
@Immutable
data class RecognizedSongUi(val title: String, val artist: String, val album: String?, val year: String?)

/** A record of the collection that holds the recognised song. */
@Immutable
data class RecognitionChoice(
    val record: RecordSummary,
    /** The title the record gives to the track. */
    val trackTitle: String,
    /** The record is the album Shazam named. */
    val sameAlbum: Boolean,
)

enum class RecognitionNotice { NotInCollection, NotRecognized, RateLimited, Unreachable, NoMicrophone }

/** What "Riconosci il disco" is doing. */
sealed interface RecognitionState {
    data object Idle : RecognitionState

    /** Listening: [progress] 0…1 of this try; the second try ([attempt] = 2) is longer. */
    data class Listening(val progress: Float, val attempt: Int) : RecognitionState
    data object Identifying : RecognitionState

    /** The song is on several records: the user says which one is on the platter. */
    data class Choose(val song: RecognizedSongUi, val choices: List<RecognitionChoice>) : RecognitionState

    /** The song is on a later side (B…): the whole record or only that side? */
    data class AskSide(val song: RecognizedSongUi, val record: RecordSummary, val side: String) : RecognitionState

    /** The user looks for the record by hand: [song] is what was heard, if anything. */
    data class Pick(val song: RecognizedSongUi?, val query: String, val results: List<RecognitionChoice>) : RecognitionState

    /** The record is on the turntable; the message offers to take it back when [undoable] (not when it was already on). */
    data class Started(val song: RecognizedSongUi?, val record: RecordSummary, val undoable: Boolean = true) : RecognitionState

    /** Nothing was put on: why. */
    data class Notice(val kind: RecognitionNotice, val song: RecognizedSongUi? = null, val retryAfterSeconds: Int? = null) : RecognitionState
}

interface RecognitionActions {
    /** Listens, recognises, and puts the record on (replacing the one that was playing). The microphone permission is already granted. */
    fun start(preferredReleaseId: Long? = null)

    /** Stops listening / identifying. */
    fun cancel()

    /** The user picked a record among several (or by hand). */
    fun choose(choice: RecognitionChoice)

    /** The answer to "whole record or only this side?". */
    fun chooseSide(wholeRecord: Boolean)

    /** Opens the search to pick the record by hand (nothing was recognised, or not the right record). */
    fun pickManually()

    /** Looks for records in the collection while picking by hand. */
    fun search(query: String)

    /** Takes back the record just put on: the one that was playing comes back. */
    fun undo()

    /** The microphone permission was refused. */
    fun microphoneDenied()

    /** Closes whatever is shown (a notice, the choice, the "started" message). */
    fun dismiss()

    /** The collection's record of a copy on the turntable (year, label…), for the card of what is playing. */
    suspend fun summaryOf(instanceKey: String): RecordSummary? = null

    object None : RecognitionActions {
        override fun start(preferredReleaseId: Long?) = Unit
        override fun cancel() = Unit
        override fun choose(choice: RecognitionChoice) = Unit
        override fun chooseSide(wholeRecord: Boolean) = Unit
        override fun pickManually() = Unit
        override fun search(query: String) = Unit
        override fun undo() = Unit
        override fun microphoneDenied() = Unit
        override fun dismiss() = Unit
    }
}

@Immutable
data class RecognitionUi(
    val state: RecognitionState = RecognitionState.Idle,
    val actions: RecognitionActions = RecognitionActions.None,
)

/** Provided once at the app root by the recognition ViewModel. */
val LocalRecognition = compositionLocalOf { RecognitionUi() }

/** Starts a recognition once when [requested] turns true (a link from the launcher shortcut or the widget), then calls [onHandled]. */
@Composable
fun RecognizeOnRequest(requested: Boolean, onHandled: () -> Unit) {
    val recognize = rememberRecognizeAction()
    androidx.compose.runtime.LaunchedEffect(requested) {
        if (requested) {
            onHandled()
            recognize()
        }
    }
}

/** What a "Riconosci" button does: asks for the microphone the first time, then starts. */
@Composable
fun rememberRecognizeAction(preferredReleaseId: Long? = null): () -> Unit {
    val preferred = rememberUpdatedState(preferredReleaseId)
    val actions = rememberUpdatedState(LocalRecognition.current.actions)
    val permission = rememberMicrophonePermission { granted -> if (granted) actions.value.start(preferred.value) else actions.value.microphoneDenied() }
    return { if (permission.needed) permission.request() else actions.value.start(preferred.value) }
}
