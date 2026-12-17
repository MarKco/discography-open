package com.ilsecondodasinistra.discography.core.data.songtexts

import com.ilsecondodasinistra.discography.core.catalog.SourceLine
import com.ilsecondodasinistra.discography.core.catalog.SourceSong
import com.ilsecondodasinistra.discography.core.data.BookTranslations
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.Normalizer

private val DOT = RegexOption.DOT_MATCHES_ALL

private fun body(reply: SongTextsHttp.Reply): String? = (reply as? SongTextsHttp.Reply.Body)?.text

private fun linesStanzas(lines: List<String>): List<List<SourceLine>> {
    val out = ArrayList<List<SourceLine>>()
    var cur = ArrayList<SourceLine>()
    for (l in lines) {
        val t = Html.clean(l)
        if (t.isNotEmpty()) cur += SourceLine(t) else if (cur.isNotEmpty()) { out += cur; cur = ArrayList() }
    }
    if (cur.isNotEmpty()) out += cur
    return out
}

/** Only the Italian text of a song page: the placer lays it over the app's own lyrics. */
private fun italianOnly(title: String, stanzas: List<List<SourceLine>>, credit: String) = FoundTranslation("", SourceSong(title, null, stanzas, emptyMap(), listOf(credit)))

/**
 * U2place (win.u2place.it): `albuminfo.asp?IDa=N` lists the songs of an album, `testi.asp?IDc=M&flalbum=N` has two columns (English | Italian), latin-1 pages.
 * Only for U2: the 39 album pages are read once per process (2 s each) to know which song is where.
 */
internal class U2PlaceSource(private val http: SongTextsHttp) : TranslationSource {
    private val gate = Mutex()
    private var songs: Map<String, Pair<String, Int>>? = null    // title key -> (song id, album id)
    private val base = "https://win.u2place.it/pages"

    private suspend fun index(): Map<String, Pair<String, Int>>? = gate.withLock {
        songs?.let { return it }
        val found = HashMap<String, Pair<String, Int>>()
        for (album in 1 until 40) {
            val text = body(http.site("$base/albuminfo.asp?IDa=$album", "ISO-8859-1")) ?: continue
            if ("<ol class=\"tracklist\">" !in text) continue
            for (m in Regex("testi\\.asp\\?IDc=(\\d+)&amp;flalbum=1\">(.*?)</a>", DOT).findAll(text)) found.putIfAbsent(BookTranslations.key(Html.unescape(m.groupValues[2])), m.groupValues[1] to album)
        }
        songs = found
        found
    }

    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? {
        if (artists.none { BookTranslations.key(it) == "u2" }) return emptyList()
        val (id, album) = (index() ?: return null)[BookTranslations.key(track.title)] ?: return emptyList()
        val page = when (val r = http.site("$base/testi.asp?IDc=$id&flalbum=$album", "ISO-8859-1")) {
            is SongTextsHttp.Reply.Body -> r.text
            SongTextsHttp.Reply.NotFound -> return emptyList()
            SongTextsHttp.Reply.Failed -> return null
        }
        val cols = Regex("<div class=\"lyr-col\">(.*?)</div>", DOT).findAll(page).map { it.groupValues[1] }.toList()
        if (cols.size < 2) return emptyList()
        fun side(c: String) = stanzasOf(linesOfHtml(Regex("<h2>.*?</h2>", DOT).replace(c, "")))
        val o = side(cols[0])
        val t = side(cols[1])
        if (o.sumOf { it.size } < 3 || t.sumOf { it.size } < 3) return emptyList()
        return listOf(FoundTranslation("U2place", SourceSong("", o, t, emptyMap(), listOf("Traduzione da U2place (win.u2place.it, canzone $id)"))))
    }
}

/** testimania.com: the Italian text only (no original). The list of a letter (`/traduzioni/<L>.html`, "Artist - Title") is read once per letter. */
internal class TestimaniaSource(private val http: SongTextsHttp) : TranslationSource {
    override val onlyWhenAlone get() = true
    private val gate = Mutex()
    private val letters = HashMap<String, Map<Pair<String, String>, String>>()

    private suspend fun letter(artist: String): Map<Pair<String, String>, String>? = gate.withLock {
        val first = BookTranslations.key(artist.removePrefix("The ")).firstOrNull() ?: return@withLock emptyMap()
        val name = if (first.isDigit()) "num" else first.uppercase()
        letters[name]?.let { return@withLock it }
        val reply = http.site("https://www.testimania.com/traduzioni/$name.html")
        val text = when (reply) {
            is SongTextsHttp.Reply.Body -> reply.text
            SongTextsHttp.Reply.NotFound -> ""
            SongTextsHttp.Reply.Failed -> return@withLock null
        }
        val map = HashMap<Pair<String, String>, String>()
        for (m in Regex("<a [^>]*href=\"/testitradotti/(\\d+)\\.html\"[^>]*>(.*?)</a>", DOT).findAll(text)) {
            val t = Html.plain(m.groupValues[2])
            val parts = Regex("(.+?)\\s+-\\s+(.+)$").find(t) ?: continue
            map.putIfAbsent(BookTranslations.key(parts.groupValues[1]) to BookTranslations.key(parts.groupValues[2]), m.groupValues[1])
        }
        letters[name] = map
        map
    }

    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? {
        for (artist in artists) {
            val id = (letter(artist) ?: return null)[BookTranslations.key(artist) to BookTranslations.key(track.title)] ?: continue
            val page = when (val r = http.site("https://www.testimania.com/testitradotti/$id.html")) {
                is SongTextsHttp.Reply.Body -> r.text
                SongTextsHttp.Reply.NotFound -> continue
                SongTextsHttp.Reply.Failed -> return null
            }
            var s = Regex("<script.*?</script>", DOT).replace(page, "")
            s = Regex("<div id=\"mobile-banner\">.*?</div>", DOT).replace(s, "")
            val lyrics = Regex("<div id=\"lyrics\">(.*?)</div>", DOT).find(s) ?: continue
            val translatedTitle = Regex("<li>Titolo Tradotto:\\s*<b>(.*?)</b></li>", DOT).find(s)?.let { Html.plain(it.groupValues[1]) }.orEmpty()
            val stanzas = linesStanzas(Html.lines(lyrics.groupValues[1]).map { Html.clean(Html.unescape(Regex("<[^>]+>").replace(it, ""))).replace(Regex("\\*+$"), "").trim() })
            if (stanzas.isEmpty()) continue
            val f = italianOnly(translatedTitle, stanzas, "Traduzione di un utente (testimania.com, canzone $id)")
            return listOf(FoundTranslation("Testimania", f.song))
        }
        return emptyList()
    }
}

/**
 * antiwarsongs.org: a song page holds the original and the translations below it (language, a comment that says who made it, the text). The author is found in the
 * site's list by name, his page lists his songs: a song counts only when the artist AND the title agree. Translations that say they are sung, adapted or recorded are not literal: skipped.
 */
internal class AntiwarsongsSource(private val http: SongTextsHttp) : TranslationSource {
    private val gate = Mutex()
    private var authors: Map<String, List<String>>? = null            // normalized name -> site author ids
    private val songsOf = HashMap<String, Map<String, String>>()      // author id -> title key -> song id
    private val skip = Regex("cantat|adattament|adattat|interpret|registrat", RegexOption.IGNORE_CASE)
    private val base = "https://www.antiwarsongs.org"

    private fun norm(x: String): String {
        val a = Normalizer.normalize(Html.unescape(x), Normalizer.Form.NFKD).filter { it.code < 128 }.lowercase().trim()
        return a.replace(Regex("^the |, the$"), "").replace(Regex("[^a-z0-9]+"), "")
    }

    private suspend fun authorList(): Map<String, List<String>>? = gate.withLock {
        authors?.let { return it }
        val text = when (val r = http.site("$base/listabiografie.php?lang=it")) {
            is SongTextsHttp.Reply.Body -> r.text
            SongTextsHttp.Reply.NotFound -> ""
            SongTextsHttp.Reply.Failed -> return null
        }
        val map = HashMap<String, MutableList<String>>()
        for (m in Regex("<option value=\"(\\d+)\">\\s*([^<]*?)\\s*(?=<option|</select)").findAll(text)) map.getOrPut(norm(m.groupValues[2])) { ArrayList() } += m.groupValues[1]
        authors = map
        map
    }

    private suspend fun songs(authorId: String): Map<String, String>? = gate.withLock {
        songsOf[authorId]?.let { return it }
        val text = when (val r = http.site("$base/do_search.php?lang=it&idartista=$authorId&stesso=1")) {
            is SongTextsHttp.Reply.Body -> r.text
            SongTextsHttp.Reply.NotFound -> ""
            SongTextsHttp.Reply.Failed -> return null
        }
        val map = HashMap<String, String>()
        for (m in Regex("<a href=\"canzone\\.php\\?id=(\\d+)&amp;lang=it\" class=\"link\">([^<]+)</a>").findAll(text)) map.putIfAbsent(BookTranslations.key(Html.unescape(m.groupValues[2])), m.groupValues[1])
        songsOf[authorId] = map
        map
    }

    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? {
        val list = authorList() ?: return null
        val key = BookTranslations.key(track.title)
        for (artist in artists) {
            val parts = artist.split(" ")
            val ids = list[norm(artist)] ?: (if (parts.size == 2) list[norm(parts[1] + parts[0])] else null) ?: continue
            for (authorId in ids) {
                val sid = (songs(authorId) ?: return null)[key] ?: continue
                val page = when (val r = http.site("$base/canzone.php?id=$sid&lang=it")) {
                    is SongTextsHttp.Reply.Body -> r.text
                    SongTextsHttp.Reply.NotFound -> continue
                    SongTextsHttp.Reply.Failed -> return null
                }
                return readAntiwarsongs(page, sid)
            }
        }
        return emptyList()
    }

    /** One FoundTranslation per Italian, literal version of a song whose original is not Italian. */
    internal fun readAntiwarsongs(page: String, sid: String): List<FoundTranslation> {
        val marks = Regex("<div class=\"(boxsong|boxvers)[^\"]*\">").findAll(page).map { it.range.first to it.groupValues[1] }.toList() + (page.length to "")
        var original: List<List<SourceLine>>? = null
        var originalLang = ""
        val versions = ArrayList<Triple<String, List<List<SourceLine>>, String>>()
        for (i in 0 until marks.size - 1) {
            val (start, kind) = marks[i]
            val block = page.substring(start, marks[i + 1].first)
            val t = Regex("<div class=\"testo[^\"]*\">(.*?)</div>", DOT).find(block) ?: continue
            if (kind == "boxsong") {
                if (original == null) {
                    original = songOf(t.groupValues[1])
                    originalLang = Regex("lang=\"([a-z]+)\"").find(t.groupValues[1])?.groupValues?.get(1).orEmpty()
                }
            } else {
                val lang = Regex("<div class=\"boxlingua\">Lingua:\\s*(.*?)</div>", DOT).find(block)?.let { Html.plain(it.groupValues[1]) }.orEmpty()
                val comment = Regex("<div class=\"commento[^\"]*\">(.*?)</div>", DOT).find(block)?.let { Html.plain(it.groupValues[1]) }.orEmpty()
                versions += Triple(lang, songOf(t.groupValues[1]), comment)
            }
        }
        val o = original ?: return emptyList()
        if (originalLang == "it") return emptyList()
        return versions.filter { (lang, song, credit) -> lang == "Italiano" && !skip.containsMatchIn(credit) && song.isNotEmpty() }.mapIndexed { n, (_, song, credit) ->
            val label = if (n == 0) "Antiwarsongs" else "Antiwarsongs ${n + 1}"
            FoundTranslation(label, SourceSong("", o, song, emptyMap(), listOf("${credit.ifEmpty { "Traduzione italiana" }} (antiwarsongs.org, canzone $sid)")))
        }
    }

    /** `song_of` of the Python reader: tags dropped, `<br>` = line, blank line = stanza; a first stanza of one short line is the title and goes. */
    private fun songOf(raw0: String): List<List<SourceLine>> {
        var raw = Regex("<a id=\"[^\"]*\"></a>").replace(raw0, "")
        raw = Regex("<(?:i|b|em|strong|span|a)\\b[^>]*>|</(?:i|b|em|strong|span|a)>").replace(raw, "")
        val lines = Html.lines(raw).map { Html.unescape(Regex("<[^>]+>").replace(it, "")).replace(' ', ' ') }
        var stanzas = linesStanzas(lines)
        if (stanzas.size > 1 && stanzas[0].size == 1 && stanzas[0][0].text.length <= 70) stanzas = stanzas.drop(1)
        return stanzas
    }
}

/**
 * pearljamonline.it (Pearl Jam and Eddie Vedder): the index page lists one page per album; each page has, per song, an `<h5>` title and two columns
 * (English | Italian). Only for Pearl Jam / Eddie Vedder / Stone Gossard tracks; the album pages are read once per process (2 s each, ~22 pages).
 */
internal class PearlJamOnlineSource(private val http: SongTextsHttp) : TranslationSource {
    private class Page(val original: List<List<SourceLine>>, val italian: List<List<SourceLine>>, val slug: String)

    private val gate = Mutex()
    private var songs: Map<String, Pair<String, Page>>? = null    // artist key + title key -> page
    private val base = "https://www.pearljamonline.it"
    private val artistKeys = setOf("pearl jam", "eddie vedder")

    private suspend fun index(): Map<String, Pair<String, Page>>? = gate.withLock {
        songs?.let { return it }
        val home = when (val r = http.site("$base/testi-traduzioni-pearl-jam-eddie-vedder/")) {
            is SongTextsHttp.Reply.Body -> r.text
            SongTextsHttp.Reply.NotFound -> ""
            SongTextsHttp.Reply.Failed -> return@withLock null
        }
        val slugs = Regex("href=\"https://www\\.pearljamonline\\.it/(?:pj-wp/)?([a-z0-9-]*(?:testi|traduzioni)[a-z0-9-]*)/\"").findAll(home)
            .map { it.groupValues[1] }.filterNot { it.startsWith("testi-traduzioni-pearl-jam") || it.startsWith("en/") }.distinct().sorted().toList()
        val found = HashMap<String, Pair<String, Page>>()
        for (slug in slugs) {
            val page = when (val r = http.site("$base/$slug/")) {
                is SongTextsHttp.Reply.Body -> r.text
                SongTextsHttp.Reply.NotFound -> continue
                SongTextsHttp.Reply.Failed -> return@withLock null
            }
            val artist = if (slug.startsWith("eddie-vedder")) "eddie vedder" else "pearl jam"
            for (part in page.split("<h5>").drop(1)) {
                val title = Html.plain(Regex("<span[^>]*></span>").replace(part.substringBefore("</h5>"), ""))
                val cells = Regex("<div class=\"siteorigin-widget-tinymce textwidget\">(.*?)</div>", DOT).findAll(part.substringBefore("<h5>")).map { it.groupValues[1] }.filter { "<h5" !in it }.toList()
                if (title.isEmpty() || cells.size < 2) continue
                val o = stanzasOf(linesOfHtml(cells[0]))
                val t = stanzasOf(linesOfHtml(cells[1]))
                if (o.sumOf { it.size } < 3 || t.sumOf { it.size } < 3) continue
                found.putIfAbsent("$artist|${BookTranslations.key(title)}", title to Page(o, t, slug))
            }
        }
        songs = found
        found
    }

    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? {
        val keys = artists.map { BookTranslations.key(it) }.filter { it in artistKeys }.distinct()
        if (keys.isEmpty()) return emptyList()
        val all = index() ?: return null
        val hit = keys.firstNotNullOfOrNull { all["$it|${BookTranslations.key(track.title)}"] } ?: return emptyList()
        val (title, page) = hit
        return listOf(FoundTranslation("Pearl Jam Online", SourceSong(title, page.original, page.italian, emptyMap(), listOf("Traduzione da Pearl Jam Online (pearljamonline.it, ${page.slug})"))))
    }
}
