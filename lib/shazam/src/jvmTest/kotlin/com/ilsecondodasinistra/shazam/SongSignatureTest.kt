package com.ilsecondodasinistra.shazam

import testsupport.orFail
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SongSignatureTest {
    /**
     * Pulses of a tone, half a second each, with a smooth envelope: a steady tone has the same strength in every pass, and a peak must be strictly stronger than its
     * neighbours in time, so a steady tone gives none (as in the original).
     */
    private fun tone(hz: Double, seconds: Int, amplitude: Double = 0.5) = FloatArray(seconds * SongSignature.SAMPLE_RATE) {
        val t = it.toDouble() / SongSignature.SAMPLE_RATE
        val envelope = sin(PI * (t % 0.5) / 0.5).let { e -> e * e }
        (amplitude * envelope * sin(2 * PI * hz * t)).toFloat()
    }

    @Test
    fun hanningWindowMatchesTheOriginalTable() {
        // Values of SongRec's HANNING_WINDOW_2048_MULTIPLIERS.
        assertEquals(2.3508e-06f, HANNING_2048[0], 1e-9f)
        assertEquals(9.4032e-06f, HANNING_2048[1], 1e-9f)
        assertEquals(0.48275f, HANNING_2048[500], 1e-5f)
        assertEquals(1.0f, HANNING_2048[1023], 1e-5f)
        assertEquals(1.0f, HANNING_2048[1024], 1e-5f)
        assertEquals(2.3508e-06f, HANNING_2048[2047], 1e-9f)
    }

    @Test
    fun aToneGivesPeaksInItsOwnBandAtItsOwnFrequency() {
        val signature = SongSignature.of(tone(1000.0, 12))
        assertTrue("no peaks", signature.peakCount > 0)
        // The strongest peak of each pulse is the tone itself (1000 Hz is in the 520–1449 band); weaker ones are the window's side lobes.
        val strongest = signature.peaks.withIndex().flatMap { (band, list) -> list.map { band to it } }.maxByOrNull { it.second.magnitude }.orFail()
        assertEquals(FrequencyBand.Mid.ordinal, strongest.first)
        assertEquals(1000.0, strongest.second.frequencyBin * (16000.0 / 2 / 1024 / 64), 25.0)
    }

    @Test
    fun silenceHasNoPeaks() {
        assertEquals(0, SongSignature.of(FloatArray(12 * SongSignature.SAMPLE_RATE)).peakCount)
    }

    @Test
    fun binaryFormatHasTheHeaderTheServerExpects() {
        val signature = SongSignature.of(tone(2000.0, 12))
        val data = signature.toBinary()
        val b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0xcafe2580L, b.getInt(0).toLong() and 0xffffffffL)
        assertEquals(0x94119c00L, b.getInt(12).toLong() and 0xffffffffL)
        assertEquals(data.size - 48, b.getInt(8))
        assertEquals(3 shl 27, b.getInt(28)) // 16 kHz
        assertEquals(12 * 16000 + 3840, b.getInt(40)) // samples + 0.24 s
        assertEquals(0x40000000, b.getInt(48))
        assertEquals(data.size - 48, b.getInt(52))
        val crc = CRC32().apply { update(data, 8, data.size - 8) }.value.toInt()
        assertEquals(crc, b.getInt(4))
        assertEquals(0x60030040 + FrequencyBand.High.ordinal, b.getInt(56)) // first band present (2000 Hz)
        assertEquals(0, data.size % 4)
    }

    @Test
    fun uriIsTheBase64OfTheBinary() {
        val signature = SongSignature.of(tone(440.0, 12))
        val uri = signature.toUri()
        assertTrue(uri.startsWith("data:audio/vnd.shazam.sig;base64,"))
        assertEquals(signature.toBinary().toList(), Base64.getDecoder().decode(uri.substringAfter(',')).toList())
    }

    @Test
    fun windowIsTwelveSecondsFromTheMiddle() {
        val twelve = 12 * SongSignature.SAMPLE_RATE
        assertEquals(twelve, SongSignature.window(FloatArray(5 * 16000)).size) // padded
        val long = FloatArray(30 * 16000) { it.toFloat() }
        val window = SongSignature.window(long)
        assertEquals(twelve, window.size)
        assertEquals((15 * 16000 - 6 * 16000).toFloat(), window.first(), 0f)
    }

    @Test
    fun peaksAreInOrderOfPassSoTheyCanBeEncodedAsDeltas() {
        val noise = java.util.Random(7)
        val signature = SongSignature.of(FloatArray(12 * 16000) { (noise.nextGaussian() * 0.1).toFloat() })
        assertTrue(signature.peakCount > 50)
        for (band in signature.peaks) band.zipWithNext().forEach { (a, b) -> assertTrue(a.pass <= b.pass) }
    }
}
