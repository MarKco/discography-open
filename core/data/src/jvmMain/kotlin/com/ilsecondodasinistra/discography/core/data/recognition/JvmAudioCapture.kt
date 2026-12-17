package com.ilsecondodasinistra.discography.core.data.recognition

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.TargetDataLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** The computer's default microphone, 16 kHz mono 16 bit little endian. */
class JvmAudioCapture : AudioCapture {
    override suspend fun record(seconds: Int, onProgress: (Float) -> Unit): FloatArray = withContext(Dispatchers.IO) {
        val format = AudioFormat(RATE.toFloat(), 16, 1, true, false)
        val info = DataLine.Info(TargetDataLine::class.java, format)
        if (!AudioSystem.isLineSupported(info)) throw MicrophoneException("Nessun microfono disponibile")
        val line = try {
            AudioSystem.getLine(info) as TargetDataLine
        } catch (e: LineUnavailableException) {
            throw MicrophoneException("Microfono occupato o non disponibile", e)
        } catch (e: SecurityException) {
            throw MicrophoneException("Microfono non utilizzabile", e)
        }
        try {
            try {
                line.open(format, RATE)
            } catch (e: LineUnavailableException) {
                throw MicrophoneException("Microfono occupato o non disponibile", e)
            }
            line.start()
            val total = seconds * RATE
            val out = FloatArray(total)
            val bytes = ByteArray(RATE / 10 * 2)
            var filled = 0
            while (filled < total) {
                ensureActive()
                val wanted = minOf(bytes.size, (total - filled) * 2)
                val read = line.read(bytes, 0, wanted)
                if (read <= 0) throw MicrophoneException("Errore di lettura dal microfono")
                for (i in 0 until read / 2) {
                    val sample = (bytes[2 * i].toInt() and 0xff) or (bytes[2 * i + 1].toInt() shl 8)
                    out[filled + i] = sample.toShort() / 32768f
                }
                filled += read / 2
                onProgress(filled.toFloat() / total)
            }
            out
        } finally {
            line.stop()
            line.close()
        }
    }

    private companion object {
        const val RATE = 16_000
    }
}
