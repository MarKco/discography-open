package com.ilsecondodasinistra.discography.core.data.recognition

import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.shazam.ShazamClient
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class SongRecognizerRateLimitTest {
    private var server: HttpServer? = null

    @After
    fun tearDown() {
        server?.stop(0)
    }

    /** A fake Shazam: [statuses] answer the requests in order (the last one repeats); a 429 carries [retryAfter]. */
    private fun recognizer(statuses: List<Int>, retryAfter: String?, pauses: MutableList<Long>, requests: AtomicInteger): SongRecognizer {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        s.createContext("/") { exchange ->
            exchange.requestBody.readBytes()
            val status = statuses[minOf(requests.getAndIncrement(), statuses.lastIndex)]
            if (status == 429) {
                retryAfter?.let { exchange.responseHeaders.add("Retry-After", it) }
                exchange.sendResponseHeaders(429, -1)
            } else {
                val body = """{"matches":[]}""".toByteArray()
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }
            exchange.close()
        }
        s.start()
        server = s
        val capture = object : AudioCapture {
            override suspend fun record(seconds: Int, onProgress: (Float) -> Unit) = FloatArray(seconds * 16000) { if (it % 7 == 0) 0.3f else -0.1f }
        }
        // The collection is only read when a song is found: none is in these tests.
        val collection = java.lang.reflect.Proxy.newProxyInstance(javaClass.classLoader, arrayOf(CollectionRepository::class.java)) { _, _, _ -> error("not used") } as CollectionRepository
        return SongRecognizer(capture, ShazamClient(baseUrl = "http://127.0.0.1:${s.address.port}/tag"), collection, pause = { pauses += it })
    }

    @Test
    fun aLimitThatLiftsAfterTheAskedPauseIsInvisible() = runBlocking {
        val pauses = mutableListOf<Long>()
        val requests = AtomicInteger()
        val outcome = recognizer(listOf(429, 200), "3", pauses, requests).recognize { }
        // Asked again after 3 s with the same signature; the answer then knows no song (twice: both tries), but it is no longer a limit.
        assertEquals(RecognitionOutcome.NotRecognized, outcome)
        assertEquals(listOf(3000L), pauses)
    }

    @Test
    fun aLimitThatStaysIsReportedWithTheWaitAsked() = runBlocking {
        val pauses = mutableListOf<Long>()
        val requests = AtomicInteger()
        val outcome = recognizer(listOf(429), "3", pauses, requests).recognize { }
        assertEquals(RecognitionOutcome.RateLimited(3), outcome)
        assertEquals(2, requests.get())
        assertEquals(listOf(3000L), pauses)
    }

    @Test
    fun withoutAHintTheDefaultPauseIsUsed() = runBlocking {
        val pauses = mutableListOf<Long>()
        val outcome = recognizer(listOf(429), null, pauses, AtomicInteger()).recognize { }
        assertEquals(RecognitionOutcome.RateLimited(null), outcome)
        assertEquals(listOf(SongRecognizer.DEFAULT_RETRY_MS), pauses)
    }

    @Test
    fun aLongWaitIsNotWaitedForAtTheTurntable() = runBlocking {
        val pauses = mutableListOf<Long>()
        val requests = AtomicInteger()
        val outcome = recognizer(listOf(429), "60", pauses, requests).recognize { }
        assertEquals(RecognitionOutcome.RateLimited(60), outcome)
        assertEquals(1, requests.get())
        assertEquals(emptyList<Long>(), pauses)
    }
}
