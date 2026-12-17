package com.ilsecondodasinistra.discography.core.data.songtexts

import testsupport.orFail
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IndexSitesTest {
    private val page = """
        <div class="boxsong x"><div class="testo"><span lang="en">Title line<br/><br/>the sea is blue<br/>and the pier is long<br/><br/>i wait for you<br/>every night alone</span></div></div>
        <div class="boxvers"><div class="boxlingua">Lingua: Italiano</div><div class="commento">Tradotta da Tizio</div>
        <div class="testo">Titolo<br/><br/>il mare è blu<br/>e il molo è lungo<br/><br/>ti aspetto<br/>ogni notte solo</div></div>
        <div class="boxvers"><div class="boxlingua">Lingua: Italiano</div><div class="commento">versione cantata da Caio</div><div class="testo">x<br/>y<br/>z</div></div>
        <div class="boxvers"><div class="boxlingua">Lingua: Français</div><div class="commento"></div><div class="testo">a<br/>b</div></div>"""

    @Test
    fun antiwarsongsKeepsOnlyLiteralItalianVersions() {
        val found = AntiwarsongsSource(SongTextsHttp()).readAntiwarsongs(page, "42")
        assertEquals(1, found.size)
        assertEquals("Antiwarsongs", found[0].label)
        assertEquals("il mare è blu", found[0].song.italian[0][0].text)
        assertEquals(2, found[0].song.original!!.size)          // the one-line first stanza is the title and goes
        assertTrue(found[0].song.generalNotes.single().contains("Tizio"))
    }

    @Test
    fun testimaniaFindsTheSongInTheLetterList() = runBlocking {
        val http = object : SongTextsHttp() {
            override suspend fun site(url: String, charset: String): Reply = Reply.Body(
                if ("traduzioni/B" in url) """<a class="x" href="/testitradotti/9.html">Band - Blue Harbor</a>"""
                else """<ul><li>Artista: <b>Band</b></li><li>Titolo Tradotto: <b>Porto blu</b></li></ul><div id="lyrics">il mare è blu<br/>e il molo è lungo<br/><br/>ti aspetto*<br/>ogni notte</div>""",
            )
        }
        val found = TestimaniaSource(http).find(AskedTrack("A1", "Blue Harbor", "Band", null), listOf("Band"))!!
        assertEquals(1, found.size)
        assertEquals("ti aspetto", found[0].song.italian[1][0].text)
        assertEquals(null, found[0].song.original)
    }

    @Test
    fun pearlJamOnlineReadsTwoColumnsUnderEachTitle() = runBlocking {
        val album = """<h5><span class="ez-toc-section" id="i"></span>ALIVE<span class="ez-toc-section-end"></span></h5>
            <div class="siteorigin-widget-tinymce textwidget"><p>Son, she said<br />Have I got a little story for you</p>
<p>What you thought was your daddy<br />Was nothin' but a...</p></div>
            <div class="siteorigin-widget-tinymce textwidget"><p>Figlio, disse<br />Ho una storiella per te</p>
<p>Quello che pensavi fosse tuo padre<br />Non era altro che un...</p></div>"""
        val http = object : SongTextsHttp() {
            override suspend fun site(url: String, charset: String): Reply = Reply.Body(
                if ("pearl-jam-ten" in url) album
                else """<a href="https://www.pearljamonline.it/pj-wp/pearl-jam-ten-testi-traduzioni/">Ten</a>""",
            )
        }
        val source = PearlJamOnlineSource(http)
        val found = source.find(AskedTrack("A1", "Alive", "Pearl Jam", null), listOf("Pearl Jam")).orFail()
        assertEquals(1, found.size)
        assertEquals("Pearl Jam Online", found[0].label)
        assertEquals("Ho una storiella per te", found[0].song.italian[0][1].text)
        assertEquals(2, found[0].song.original.orFail().size)
        assertTrue(source.find(AskedTrack("A1", "Alive", "Someone Else", null), listOf("Someone Else")).orFail().isEmpty())
    }
}
