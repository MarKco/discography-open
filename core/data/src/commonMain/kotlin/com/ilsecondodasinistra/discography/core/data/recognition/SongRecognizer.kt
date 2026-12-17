package com.ilsecondodasinistra.discography.core.data.recognition

import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.model.SongDecision
import com.ilsecondodasinistra.discography.core.model.SongMatcher
import com.ilsecondodasinistra.shazam.RecognizedSong
import com.ilsecondodasinistra.shazam.ShazamClient
import com.ilsecondodasinistra.shazam.ShazamResult
import com.ilsecondodasinistra.shazam.SongSignature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** What the recognition is doing, for the screen. */
sealed interface RecognitionPhase {
    /** Listening: [progress] 0…1 of this try, [attempt] 1 or 2 (the second one is longer). */
    data class Listening(val progress: Float, val attempt: Int) : RecognitionPhase
    data object Identifying : RecognitionPhase
}

sealed interface RecognitionOutcome {
    /**
     * Shazam knows the song. [decision] says what the collection has; [songPositionMs] is how far into the song the record was when the answer came
     * (null when Shazam gave no offset).
     */
    data class Found(val song: RecognizedSong, val decision: SongDecision, val songPositionMs: Long?) : RecognitionOutcome

    /** Nothing recognised after both tries (the sound was too quiet, too noisy, or the song is not in Shazam's catalog). */
    data object NotRecognized : RecognitionOutcome
    /** Shazam limited this network, also on the second ask: [retryAfterSeconds] is what it said to wait (null = it did not say). */
    data class RateLimited(val retryAfterSeconds: Int?) : RecognitionOutcome
    /** No network, or Shazam did not answer as expected. */
    data class Unreachable(val message: String) : RecognitionOutcome
    data class NoMicrophone(val message: String) : RecognitionOutcome
}

/**
 * "Riconosci il disco": listens to the record on the turntable (10 s, then once more for 15 s if Shazam does not know it), asks Shazam and looks the song up in the
 * collection. The sound never leaves the device: only the signature (see [SongSignature]) is sent.
 */
class SongRecognizer(
    private val capture: AudioCapture,
    private val client: ShazamClient,
    private val collection: CollectionRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val pause: suspend (Long) -> Unit = { delay(it) },
) {
    /** [preferredReleaseId]: the record whose page the user is on; if the song is on several records and it is one of them, it is the one (see [SongMatcher.decide]). */
    suspend fun recognize(preferredReleaseId: Long? = null, onPhase: (RecognitionPhase) -> Unit): RecognitionOutcome {
        var limitedBefore = false
        for ((index, seconds) in TRIES.withIndex()) {
            val attempt = index + 1
            onPhase(RecognitionPhase.Listening(0f, attempt))
            val samples = try {
                capture.record(seconds) { onPhase(RecognitionPhase.Listening(it, attempt)) }
            } catch (e: MicrophoneException) {
                return RecognitionOutcome.NoMicrophone(e.message.orEmpty())
            }
            val capturedAt = clock()
            // Not quiet but exactly zero: the system hands a silent stream to an app that may not listen (macOS without permission, a muted microphone).
            if (samples.none { it != 0f }) return RecognitionOutcome.NoMicrophone("Il microfono non sente nulla: controlla il permesso o che non sia disattivato")
            onPhase(RecognitionPhase.Identifying)
            val signature = withContext(Dispatchers.Default) { SongSignature.of(samples) }
            var result = client.recognize(signature)
            // Limited: the limit is per address and often a short one, so the same signature is sent once more after the pause the server asks for
            // (a few seconds when it does not say), unless it asks for longer than is worth waiting at the turntable.
            if (result is ShazamResult.RateLimited && !limitedBefore) {
                limitedBefore = true
                val wait = result.retryAfterMs ?: DEFAULT_RETRY_MS
                if (wait <= MAX_AUTO_WAIT_MS) {
                    pause(wait.coerceAtLeast(MIN_RETRY_MS))
                    result = client.recognize(signature)
                }
            }
            when (result) {
                is ShazamResult.Match -> return found(result.song, seconds, capturedAt, preferredReleaseId)
                is ShazamResult.NoMatch -> Unit
                is ShazamResult.RateLimited -> return RecognitionOutcome.RateLimited(result.retryAfterMs?.let { ((it + 999) / 1000).toInt() })
                is ShazamResult.Failure -> return RecognitionOutcome.Unreachable(result.message)
            }
        }
        return RecognitionOutcome.NotRecognized
    }

    private suspend fun found(song: RecognizedSong, recordedSeconds: Int, capturedAt: Long, preferredReleaseId: Long?): RecognitionOutcome.Found {
        val summaries = collection.observeSummaries().first()
        val decision = withContext(Dispatchers.Default) {
            SongMatcher.decide(SongMatcher.find(song.title, song.artist, song.album, summaries), preferredReleaseId)
        }
        return RecognitionOutcome.Found(song, decision, songPositionMs(song.offsetSeconds, recordedSeconds, clock() - capturedAt))
    }

    companion object {
        /** Seconds listened at the first and the second try. */
        val TRIES = listOf(10, 15)

        /** The pause before asking again after a 429 that names no time, the shortest one worth waiting, and the longest one waited for without asking the user. */
        const val DEFAULT_RETRY_MS = 5_000L
        const val MIN_RETRY_MS = 1_000L
        const val MAX_AUTO_WAIT_MS = 20_000L

        /**
         * Where the song is now. [offsetSeconds] is where the window the signature covers starts; the window is the whole recording, or its middle
         * [SongSignature.WINDOW_SECONDS] when longer; [sinceCaptureMs] is the time spent asking.
         */
        fun songPositionMs(offsetSeconds: Double?, recordedSeconds: Int, sinceCaptureMs: Long): Long? {
            offsetSeconds ?: return null
            val windowStart = ((recordedSeconds - SongSignature.WINDOW_SECONDS) / 2.0).coerceAtLeast(0.0)
            return ((offsetSeconds + recordedSeconds - windowStart) * 1000).toLong() + sinceCaptureMs
        }
    }
}
