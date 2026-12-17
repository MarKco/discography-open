package com.ilsecondodasinistra.discography.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationLog
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationLogEntry
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationLogKind
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TranslationLogTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun log(scope: CoroutineScope): TranslationLog {
        val store = PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "s.preferences_pb") }
        return TranslationLog(AppDataStores(store, store, store, store))
    }

    private fun entry(at: Long, kind: TranslationLogKind = TranslationLogKind.Placed, detail: String = "") =
        TranslationLogEntry(at, kind, "Album – Artist", "A1 Song", "Infinititesti", detail)

    @Test
    fun `newest first, capped, old days dropped, cleared`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val log = log(scope)
        val now = System.currentTimeMillis()
        log.add(listOf(entry(now - 2), entry(now - 1)))
        log.add(listOf(entry(now, TranslationLogKind.Failed, "HTTP 403")))
        assertEquals(listOf(now, now - 1, now - 2), log.entries.first().map { it.at }.let { l -> l.sortedDescending() })
        assertEquals("HTTP 403", log.entries.first().first().detail)
        log.add(listOf(entry(now - (TranslationLog.DAYS + 1) * 86_400_000L)))
        assertEquals(3, log.entries.first().size)
        log.add(List(TranslationLog.LIMIT + 50) { entry(now + it) })
        assertEquals(TranslationLog.LIMIT, log.entries.first().size)
        log.clear()
        assertTrue(log.entries.first().isEmpty())
        scope.cancel()
    }
}
