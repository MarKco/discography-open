package com.ilsecondodasinistra.discography.core.data.recognition

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.data.ImageTranscoder
import com.ilsecondodasinistra.discography.core.data.DesktopData
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class RecognitionHistoryTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var data: DesktopData? = null

    @After
    fun tearDown() {
        runBlocking { scope.coroutineContext[Job].orFail().cancelAndJoin() }
        data?.close()
    }

    private fun history(): RecognitionHistory {
        val d = DesktopData(Files.createTempDirectory("discography-history").toFile(), File("src/main/assets/catalog"), "test", NoTranscoder, scope)
        data = d
        return d.koin.get()
    }

    private object NoTranscoder : ImageTranscoder {
        override fun toWebp(source: File, target: File, thumb: File?, thumbWidth: Int) = Unit
    }

    private fun entry(at: Long, result: RecognitionResult = RecognitionResult.Played) = RecognitionEntry(at, result, "T$at", "A")

    @Test
    fun newestFirstAndKept() = runBlocking {
        val h = history()
        h.add(entry(1)); h.add(entry(2)); h.add(entry(3, RecognitionResult.NotInCollection))
        assertEquals(listOf(3L, 2L, 1L), h.entries.first().map { it.at })
        assertEquals(RecognitionResult.NotInCollection, h.entries.first().first().result)
    }

    @Test
    fun onlyTheLastHundredAreKept() = runBlocking {
        val h = history()
        for (i in 1..RecognitionHistory.LIMIT + 5) h.add(entry(i.toLong()))
        val all = h.entries.first()
        assertEquals(RecognitionHistory.LIMIT, all.size)
        assertEquals(RecognitionHistory.LIMIT + 5L, all.first().at)
    }

    @Test
    fun removeAndClear() = runBlocking {
        val h = history()
        h.add(entry(1)); h.add(entry(2))
        h.remove(1)
        assertEquals(listOf(2L), h.entries.first().map { it.at })
        h.clear()
        assertEquals(emptyList<RecognitionEntry>(), h.entries.first())
    }
}
