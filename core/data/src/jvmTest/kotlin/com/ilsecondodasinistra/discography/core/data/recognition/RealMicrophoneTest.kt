package com.ilsecondodasinistra.discography.core.data.recognition

import com.ilsecondodasinistra.shazam.ShazamClient
import com.ilsecondodasinistra.shazam.SongSignature
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Real microphone and real network: `LISTEN_MIC=1 ./gradlew :core:data:jvmTest --tests '*RealMicrophoneTest*' -i`. Skipped without the variable. */
class RealMicrophoneTest {
    @Test
    fun listensAndAsksShazam() {
        assumeTrue(System.getenv("LISTEN_MIC") != null)
        runBlocking {
            val samples = JvmAudioCapture().record(10) { }
            val peak = samples.maxOf { kotlin.math.abs(it) }
            val rms = kotlin.math.sqrt(samples.sumOf { (it * it).toDouble() } / samples.size)
            println("MIC samples=${samples.size} peak=$peak rms=$rms")
            val signature = SongSignature.of(samples)
            println("MIC peaks=${signature.peakCount}")
            println("MIC result=${ShazamClient().recognize(signature)}")
        }
    }
}
