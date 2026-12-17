package com.ilsecondodasinistra.discography.core.data.songtexts

import testsupport.orFail
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InfinititestiSourceTest {
    private val content = """<p>intro</p><h3>Testo.</h3><p>“the sea is blue<br />and the pier is long</p><p>i wait for you<br />every night alone”</p>
        <h3>Traduzione.</h3><p>il mare è blu (1)<br />e il molo è lungo</p><p>ti aspetto<br />ogni notte solo</p><p>(Traduzione a cura di Tizio)</p>
        <h3>Note.</h3><p><strong>(1)</strong> il blu è un colore.</p>"""

    @Test
    fun readsTextTranslationNotesAndCredit() {
        val song = readInfinititesti(WpPost("7", "A – B (testo e traduzione)", content)).orFail()
        assertEquals(2, song.original.orFail().size)
        assertEquals("the sea is blue", song.original.orFail()[0][0].text)
        assertEquals("il mare è blu", song.italian[0][0].text)
        assertEquals(listOf("7#1"), song.italian[0][0].noteIds)
        assertEquals("il blu è un colore.", song.comments["7#1"])
        assertTrue(song.generalNotes.last().contains("Tizio"))
    }

    @Test
    fun aPostWithoutBothSectionsIsNothing() {
        assertEquals(null, readInfinititesti(WpPost("1", "x", "<p>nothing</p>")))
    }

    @Test
    fun findsThePostBySearchAndOnlyWhenArtistAndTitleAgree() = runBlocking {
        val body = """[{"id":7,"title":{"rendered":"Artist &#8211; Blue Harbor (testo e traduzione)"},"content":{"rendered":${kotlinx.serialization.json.JsonPrimitive(content)}}},
            {"id":8,"title":{"rendered":"Other &#8211; Blue Harbor (testo e traduzione)"},"content":{"rendered":${kotlinx.serialization.json.JsonPrimitive(content)}}}]"""
        val http = object : SongTextsHttp() {
            override suspend fun site(url: String, charset: String) = Reply.Body(body)
        }
        val found = InfinititestiSource(http).find(AskedTrack("A1", "Blue Harbor", "Artist", null), listOf("Artist")).orFail()
        assertEquals(1, found.size)
        assertEquals("Infinititesti", found[0].label)
    }
}
