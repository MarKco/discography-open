package com.ilsecondodasinistra.shazam

import testsupport.orFail
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class ShazamClientTest {
    @Test
    fun parsesAMatch() {
        val answer = """
            {"matches":[{"id":"1","offset":119.82,"timeskew":0.0,"frequencyskew":0.0}],"timestamp":1,"tagid":"x",
             "track":{"key":"123","title":"Inevitabilmente (Lettera dal carcere)","subtitle":"Fiorella Mannoia","isrc":"ITM000300406",
              "images":{"coverart":"https://example.org/c.jpg"},
              "sections":[{"type":"SONG","metadata":[{"title":"Album","text":"I Treni a Vapore"},{"title":"Label","text":"Epic"},{"title":"Released","text":"1991"}]},{"type":"VIDEO"}]}}
        """.trimIndent()
        val match = ShazamClient.parse(answer) as ShazamResult.Match
        assertEquals("Inevitabilmente (Lettera dal carcere)", match.song.title)
        assertEquals("Fiorella Mannoia", match.song.artist)
        assertEquals("I Treni a Vapore", match.song.album)
        assertEquals("1991", match.song.released)
        assertEquals("ITM000300406", match.song.isrc)
        assertEquals(119.82, match.song.offsetSeconds.orFail(), 1e-9)
    }

    @Test
    fun anAnswerWithoutTrackIsNoMatchWithTheSuggestedPause() {
        assertEquals(ShazamResult.NoMatch(12000), ShazamClient.parse("""{"matches":[],"tagid":"x","retryms":12000}"""))
        assertEquals(ShazamResult.NoMatch(null), ShazamClient.parse("""{"matches":[]}"""))
    }

    @Test
    fun aTrackWithoutTitleOrArtistIsNotAMatch() {
        assertTrue(ShazamClient.parse("""{"track":{"key":"1","title":"x"}}""") is ShazamResult.NoMatch)
    }

    @Test
    fun missingOptionalFieldsAreNull() {
        val match = ShazamClient.parse("""{"track":{"title":"A","subtitle":"B"}}""") as ShazamResult.Match
        assertNull(match.song.album)
        assertNull(match.song.offsetSeconds)
        assertNull(match.song.coverUrl)
    }

    @Test
    fun retryAfterIsReadInSecondsAndNothingElse() {
        assertEquals(7000L, ShazamClient.parseRetryAfter(" 7 "))
        assertEquals(0L, ShazamClient.parseRetryAfter("0"))
        assertNull(ShazamClient.parseRetryAfter(null))
        assertNull(ShazamClient.parseRetryAfter("-3"))
        assertNull(ShazamClient.parseRetryAfter("Wed, 21 Oct 2026 07:28:00 GMT"))
        assertEquals(86_400_000L, ShazamClient.parseRetryAfter("999999999"))
    }

    @Test
    fun a429CarriesWhatTheServerAsksToWait() {
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        var retryAfter: String? = "7"
        server.createContext("/") { exchange ->
            exchange.requestBody.readBytes()
            retryAfter?.let { exchange.responseHeaders.add("Retry-After", it) }
            exchange.sendResponseHeaders(429, -1)
            exchange.close()
        }
        server.start()
        try {
            val client = ShazamClient(baseUrl = "http://127.0.0.1:${server.address.port}/tag")
            val signature = SongSignature.of(FloatArray(12 * 16000))
            assertEquals(ShazamResult.RateLimited(7000), runBlocking { client.recognize(signature) })
            retryAfter = null
            assertEquals(ShazamResult.RateLimited(null), runBlocking { client.recognize(signature) })
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun notJsonIsAFailure() {
        assertTrue(ShazamClient.parse("<html>") is ShazamResult.Failure)
    }

    @Test
    fun requestCarriesTheSignatureAndOnlyFixedPlaceAndZone() {
        val signature = SongSignature.of(FloatArray(12 * 16000))
        val body = Json.parseToJsonElement(ShazamClient.requestBody(signature, 1_731_400_000_000)).jsonObject
        assertEquals("1731400000000", body["timestamp"].orFail().jsonPrimitive.content)
        assertEquals("Europe/Paris", body["timezone"].orFail().jsonPrimitive.content)
        assertEquals("12000", body["signature"].orFail().jsonObject["samplems"].orFail().jsonPrimitive.content)
        assertTrue(body["signature"].orFail().jsonObject["uri"].orFail().jsonPrimitive.content.startsWith("data:audio/vnd.shazam.sig;base64,"))
        assertEquals("45", body["geolocation"].orFail().jsonObject["latitude"].orFail().jsonPrimitive.content)
    }

    /** Real network: `SHAZAM_WAV=/path/mono16k.wav ./gradlew :lib:shazam:jvmTest --tests '*realRecording*' -i`. Skipped without the variable. */
    @Test
    fun realRecording() {
        val path = System.getenv("SHAZAM_WAV")
        assumeTrue(path != null)
        val samples = readWav16kMono(File(path.orFail()))
        val signature = SongSignature.of(samples)
        println("SHAZAM peaks=${signature.peakCount} bands=${signature.peaks.map { it.size }}")
        val result = runBlocking { ShazamClient().recognize(signature) }
        println("SHAZAM result=$result")
    }

    private fun readWav16kMono(file: File): FloatArray {
        val bytes = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        while (pos + 8 <= bytes.limit()) {
            val id = String(ByteArray(4) { bytes.get(pos + it) })
            val size = bytes.getInt(pos + 4)
            if (id == "data") {
                val n = minOf(size, bytes.limit() - pos - 8) / 2
                return FloatArray(n) { bytes.getShort(pos + 8 + it * 2) / 32768f }
            }
            pos += 8 + size
        }
        error("no data chunk")
    }
}
