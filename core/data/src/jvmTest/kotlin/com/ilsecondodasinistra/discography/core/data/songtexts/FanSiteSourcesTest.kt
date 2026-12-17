package com.ilsecondodasinistra.discography.core.data.songtexts

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FanSiteSourcesTest {
    @Test
    fun testiRockPairsEachOriginalStanzaWithTheBoldOne() {
        val html = """<div class="textun"><p>one two three<br/>four five six</p><p><strong>uno due tre<br/>quattro cinque sei</strong></p><p>seven eight nine</p><p><strong>sette otto nove</strong></p></div>"""
        val page = readTestiRock(WpPost("1", "Song &#8211; Artist".let { Html.unescape(it) }, html), "x").orFail()
        assertEquals("Artist", page.artist)
        assertEquals(2, page.original.size)
        assertEquals("uno due tre", page.italian[0][0].text)
    }

    @Test
    fun mbMusicReadsBoldEnglishDashItalian() {
        val html = """<p><strong>I am here</strong> &#8211; Io sono qui<br /><strong>You are there</strong> – Tu sei là</p><p><strong>Come on</strong> – Dai<br /><strong>Go away</strong> – Vai via</p>"""
        val page = readMbMusic(WpPost("1", "Artist – Song – Testo e Traduzione", html), "x").orFail()
        assertEquals("Io sono qui", page.italian[0][0].text)
        assertEquals(2, page.original.size)
    }

    @Test
    fun canzoniMetalNeedsBothColumns() {
        val ok = """<div class="texten"><h3>T</h3><p>a b c<br/>d e f<br/>g h i</p></div><div class="textit"><h3>T</h3><p>x y z<br/>w v u<br/>t s r</p></div>"""
        assertNotNull(readCanzoniMetal(WpPost("1", "Song – Artist", ok), "x"))
        assertNull(readCanzoniMetal(WpPost("1", "Song – Artist", "<p>nothing</p>"), "x"))
    }

    @Test
    fun bowieKeepsNumberedNotes() {
        val html = """<div class="wp-block-column"><p>a b c<br/>d e f<br/>g h i</p></div><div class="wp-block-column"><p>uno due tre<sup>1</sup><br/>quattro cinque sei<br/>sette otto nove</p></div><p><sup>1</sup> una nota</p><p>commento</p>"""
        val page = readBowie(WpPost("1", "Heroes | Testo e Traduzione", html), "x").orFail()
        assertEquals(listOf("n1"), page.italian[0][0].noteIds)
        assertEquals("una nota", page.comments["n1"])
        assertEquals("commento", page.essay)
    }
}
