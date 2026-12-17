package com.ilsecondodasinistra.shazam

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Audio fingerprint in the format Shazam's apps send ("signature"): the spectral peaks of a few seconds of sound, in four frequency bands. Pure and deterministic.
 *
 * Port of the open source SongRec's `fingerprinting` (GPLv3, marin-m), which reverse engineered the Android app: 16 kHz mono, FFT of 2048 samples every 128, peak spreading
 * in frequency and time, a peak is a bin higher than its neighbours 46 passes ago. Only the sound's shape leaves the phone, never the recording.
 */
class SongSignature(
    val sampleRateHz: Int,
    val numberSamples: Int,
    /** Peaks of each [FrequencyBand], in the order they were found (by pass, then by bin). */
    val peaks: List<List<SignaturePeak>>,
) {
    val peakCount: Int get() = peaks.sumOf { it.size }

    /** The signature as the data URI the recognition request carries. */
    fun toUri(): String = DATA_URI_PREFIX + Base64.getEncoder().encodeToString(toBinary())

    fun toBinary(): ByteArray {
        val bands = peaks.mapIndexedNotNull { band, list -> if (list.isEmpty()) null else band to encodePeaks(list) }
        val size = HEADER_SIZE + 8 + bands.sumOf { 8 + it.second.size + padding(it.second.size) }
        val buffer = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putInt(MAGIC_1.toInt())
        buffer.putInt(0) // crc32, written below
        buffer.putInt(size - HEADER_SIZE)
        buffer.putInt(MAGIC_2.toInt())
        repeat(3) { buffer.putInt(0) }
        buffer.putInt(sampleRateId(sampleRateHz) shl 27)
        repeat(2) { buffer.putInt(0) }
        buffer.putInt(numberSamples + (sampleRateHz * 0.24f).toInt())
        buffer.putInt((15 shl 19) + 0x40000)
        buffer.putInt(0x40000000)
        buffer.putInt(size - HEADER_SIZE)
        for ((band, bytes) in bands) {
            buffer.putInt(BAND_ID_BASE + band)
            buffer.putInt(bytes.size)
            buffer.put(bytes)
            repeat(padding(bytes.size)) { buffer.put(0) }
        }
        val out = buffer.array()
        val crc = CRC32().apply { update(out, 8, out.size - 8) }.value.toInt()
        ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN).putInt(4, crc)
        return out
    }

    private fun encodePeaks(list: List<SignaturePeak>): ByteArray {
        val out = ByteBuffer.allocate(list.size * 10).order(ByteOrder.LITTLE_ENDIAN)
        var pass = 0
        for (peak in list) {
            if (peak.pass - pass >= 255) {
                out.put(0xff.toByte())
                out.putInt(peak.pass)
                pass = peak.pass
            }
            out.put((peak.pass - pass).toByte())
            out.putShort(peak.magnitude.toShort())
            out.putShort(peak.frequencyBin.toShort())
            pass = peak.pass
        }
        return out.array().copyOf(out.position())
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        /** Seconds of sound a recognition looks at (the app uses the middle of a longer recording). */
        const val WINDOW_SECONDS = 12

        private const val DATA_URI_PREFIX = "data:audio/vnd.shazam.sig;base64,"
        private const val HEADER_SIZE = 48
        private const val MAGIC_1 = 0xcafe2580L
        private const val MAGIC_2 = 0x94119c00L
        private const val BAND_ID_BASE = 0x60030040

        private fun padding(size: Int) = (4 - size % 4) % 4

        private fun sampleRateId(hz: Int) = when (hz) {
            8000 -> 1
            11025 -> 2
            16000 -> 3
            32000 -> 4
            44100 -> 5
            48000 -> 6
            else -> throw IllegalArgumentException("Unsupported sample rate $hz")
        }

        /**
         * The signature of what a recognition should listen to: [samples] are mono, 16 kHz, -1…1. Shorter than [WINDOW_SECONDS] is padded with silence, longer
         * is cut to its middle (the start of a recording is where the hand was still moving).
         */
        fun of(samples: FloatArray): SongSignature = SongSignatureGenerator().generate(window(samples))

        /** The 12 seconds [of] looks at. */
        fun window(samples: FloatArray): FloatArray {
            val wanted = WINDOW_SECONDS * SAMPLE_RATE
            if (samples.size < wanted) return samples.copyOf(wanted)
            if (samples.size == wanted) return samples
            val middle = samples.size / 2
            return samples.copyOfRange(middle - wanted / 2, middle + wanted / 2)
        }
    }
}

class SignaturePeak(val pass: Int, val magnitude: Int, val frequencyBin: Int)

/** The four bands peaks are sorted into, by frequency. */
enum class FrequencyBand(val fromHz: Int, val toHz: Int) {
    Low(250, 519), Mid(520, 1449), High(1450, 3499), Top(3500, 5500);

    companion object {
        fun of(hz: Int): FrequencyBand? = entries.firstOrNull { hz in it.fromHz..it.toHz }
    }
}

/** `0.5 · (1 − cos(2π (i + 1) / 2049))`: the Hanning window over 2048 samples the original ships as a table (zeros at both ends left out). */
internal val HANNING_2048 = FloatArray(2048) { (0.5 * (1.0 - cos(2.0 * PI * (it + 1) / 2049.0))).toFloat() }

internal class SongSignatureGenerator {
    private val ring = ShortArray(2048)
    private var ringIndex = 0
    private val reordered = DoubleArray(2048)
    private val imaginary = DoubleArray(2048)

    private val fftOutputs = Array(256) { FloatArray(1025) }
    private var fftIndex = 0
    private val spreadOutputs = Array(256) { FloatArray(1025) }
    private var spreadIndex = 0
    private var spreadDone = 0

    private val peaks = List(4) { ArrayList<SignaturePeak>() }

    private val cosTable = DoubleArray(1024) { cos(-2.0 * PI * it / 2048.0) }
    private val sinTable = DoubleArray(1024) { sin(-2.0 * PI * it / 2048.0) }

    fun generate(samples: FloatArray): SongSignature {
        val chunk = ShortArray(128)
        for (start in 0..samples.size - 128 step 128) {
            for (i in 0 until 128) chunk[i] = toS16(samples[start + i])
            doFft(chunk)
            doPeakSpreading()
            spreadDone++
            if (spreadDone >= 46) doPeakRecognition()
        }
        return SongSignature(SongSignature.SAMPLE_RATE, samples.size, peaks)
    }

    private fun toS16(sample: Float): Short = (sample * 32768f).coerceIn(-32768f, 32767f).toInt().toShort()

    private fun doFft(chunk: ShortArray) {
        chunk.copyInto(ring, ringIndex)
        ringIndex = (ringIndex + 128) and 2047
        for (i in 0 until 2048) {
            reordered[i] = (ring[(i + ringIndex) and 2047] * HANNING_2048[i]).toDouble()
            imaginary[i] = 0.0
        }
        fft(reordered, imaginary)
        val out = fftOutputs[fftIndex]
        for (bin in 0..1024) {
            val power = (reordered[bin] * reordered[bin] + imaginary[bin] * imaginary[bin]) / (1 shl 17)
            out[bin] = max(power.toFloat(), 0.0000000001f)
        }
        fftIndex = (fftIndex + 1) and 255
    }

    /** In place radix-2 FFT of 2048 points. */
    private fun fft(re: DoubleArray, im: DoubleArray) {
        val n = 2048
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val half = len / 2
            val step = n / len
            var start = 0
            while (start < n) {
                for (k in 0 until half) {
                    val wr = cosTable[k * step]
                    val wi = sinTable[k * step]
                    val a = start + k
                    val b = a + half
                    val xr = re[b] * wr - im[b] * wi
                    val xi = re[b] * wi + im[b] * wr
                    re[b] = re[a] - xr; im[b] = im[a] - xi
                    re[a] += xr; im[a] += xi
                }
                start += len
            }
            len = len shl 1
        }
    }

    private fun doPeakSpreading() {
        val real = fftOutputs[(fftIndex - 1) and 255]
        val spread = spreadOutputs[spreadIndex]
        real.copyInto(spread)
        // In frequency: each bin takes the highest of itself and the next two.
        for (p in 0..1022) spread[p] = max(max(spread[p], spread[p + 1]), spread[p + 2])
        // In time: the three-, one- and six-passes-old spectra take the maximum too.
        for (former in intArrayOf(1, 3, 6)) {
            val old = spreadOutputs[(spreadIndex - former) and 255]
            for (p in 0..1024) old[p] = max(old[p], spread[p])
        }
        spreadIndex = (spreadIndex + 1) and 255
    }

    private fun doPeakRecognition() {
        val fft46 = fftOutputs[(fftIndex - 46) and 255]
        val spread49 = spreadOutputs[(spreadIndex - 49) and 255]
        for (bin in 10..1014) {
            val v = fft46[bin]
            if (v < 1f / 64f || v < spread49[bin - 1]) continue
            var neighbours = 0f
            for (offset in FREQUENCY_NEIGHBOURS) neighbours = max(neighbours, spread49[bin + offset])
            if (v <= neighbours) continue
            var around = neighbours
            for (offset in TIME_NEIGHBOURS) around = max(around, spreadOutputs[(spreadIndex + offset) and 255][bin - 1])
            if (v <= around) continue

            val magnitude = magnitude(v)
            val before = magnitude(fft46[bin - 1])
            val after = magnitude(fft46[bin + 1])
            val variation1 = magnitude * 2f - before - after
            val variation2 = (after - before) * 32f / variation1
            val correctedBin = (bin * 64 + variation2.toInt()) and 0xFFFF
            val hz = (correctedBin * (16000f / 2f / 1024f / 64f)).toInt()
            val band = FrequencyBand.of(hz) ?: continue
            peaks[band.ordinal].add(SignaturePeak(spreadDone - 46, min(max(magnitude, 0f), 65535f).toInt(), correctedBin))
        }
    }

    private fun magnitude(power: Float): Float = max(ln(power), 1f / 64f) * 1477.3f + 6144f

    private companion object {
        val FREQUENCY_NEIGHBOURS = intArrayOf(-10, -7, -4, -3, 1, 2, 5, 8)
        val TIME_NEIGHBOURS = intArrayOf(-53, -45, 165, 172, 179, 186, 193, 200, 214, 221, 228, 235, 242, 249)
    }
}
