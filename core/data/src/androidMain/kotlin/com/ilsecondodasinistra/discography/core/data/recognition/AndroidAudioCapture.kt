package com.ilsecondodasinistra.discography.core.data.recognition

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** The phone's microphone, 16 kHz mono 16 bit (what the fingerprint wants, no resampling). */
internal class AndroidAudioCapture(private val context: Context) : AudioCapture {
    @SuppressLint("MissingPermission") // checked just below
    override suspend fun record(seconds: Int, onProgress: (Float) -> Unit): FloatArray = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            throw MicrophoneException("Permesso del microfono mancante")
        }
        val total = seconds * RATE
        val minBuffer = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuffer <= 0) throw MicrophoneException("Microfono non disponibile")
        val recorder = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuffer, RATE))
        } catch (e: SecurityException) {
            throw MicrophoneException("Microfono non utilizzabile", e)
        }
        try {
            if (recorder.state != AudioRecord.STATE_INITIALIZED) throw MicrophoneException("Microfono occupato o non disponibile")
            val out = FloatArray(total)
            val chunk = ShortArray(RATE / 10)
            recorder.startRecording()
            var filled = 0
            while (filled < total) {
                ensureActive()
                val read = recorder.read(chunk, 0, minOf(chunk.size, total - filled))
                if (read < 0) throw MicrophoneException("Errore di lettura dal microfono ($read)")
                for (i in 0 until read) out[filled + i] = chunk[i] / 32768f
                filled += read
                onProgress(filled.toFloat() / total)
            }
            out
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
    }

    private companion object {
        const val RATE = 16_000
    }
}
