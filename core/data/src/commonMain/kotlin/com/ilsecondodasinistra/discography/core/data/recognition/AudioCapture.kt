package com.ilsecondodasinistra.discography.core.data.recognition

/** Records what the microphone hears. Android = `AudioRecord`, desktop = `javax.sound`. */
interface AudioCapture {
    /**
     * Records [seconds] of mono 16 kHz sound (samples -1…1), reporting [onProgress] (0…1) while it listens. Cancelling the coroutine stops the recording.
     * @throws MicrophoneException when there is no microphone or it may not be used.
     */
    suspend fun record(seconds: Int, onProgress: (Float) -> Unit): FloatArray
}

/** The microphone can't be used: no permission, none present, or another app holds it. */
class MicrophoneException(message: String, cause: Throwable? = null) : Exception(message, cause)
