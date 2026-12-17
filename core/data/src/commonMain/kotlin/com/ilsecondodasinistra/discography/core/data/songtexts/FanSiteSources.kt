package com.ilsecondodasinistra.discography.core.data.songtexts

import com.ilsecondodasinistra.discography.core.catalog.SourceLine
import com.ilsecondodasinistra.discography.core.catalog.SourceSong
import com.ilsecondodasinistra.discography.core.data.BookTranslations

/** A page of a fan site read into the two texts: [artist] = null when the site is about one artist only. */
internal class SitePage(val artist: String?, val title: String, val original: List<List<SourceLine>>, val italian: List<List<SourceLine>>,
                        val credit: String, val essay: String = "", val comments: Map<String, String> = emptyMap())

private val DOT = RegexOption.DOT_MATCHES_ALL

/** `lines_of_html` of the importer: `<br>`, `</div>` and `</p>` end a line, an empty one is a stanza break (null). */
internal fun linesOfHtml(fragment: String): List<String?> =
    Regex("<[^>]+>").replace(Regex("<br\\s*/?>|</div>|</p>").replace(fragment, "\n"), "").split("\n").map { Html.clean(Html.unescape(it)).ifEmpty { null } }

/** `song_from_lines`: text lines grouped in stanzas at the nulls. */
internal fun stanzasOf(lines: List<String?>): List<List<SourceLine>> {
    val out = ArrayList<List<SourceLine>>()
    var cur = ArrayList<SourceLine>()
    for (l in lines) {
        if (l != null) cur += SourceLine(l) else if (cur.isNotEmpty()) { out += cur; cur = ArrayList() }
    }
    if (cur.isNotEmpty()) out += cur
    return out
}

private fun count(s: List<List<SourceLine>>) = s.sumOf { it.size }

private fun toSong(p: SitePage, label: String) = SourceSong(
    title = "", original = p.original, italian = p.italian, comments = p.comments,
    generalNotes = listOfNotNull(p.essay.takeIf { it.isNotBlank() }?.let { "Commento di $label\n\n$it" }, p.credit),
)

/**
 * A WordPress fan site found by its own search: the post whose title gives the same artist and title as the track is read by [read]. [onlyArtist] = the site is
 * about one artist (no request for the others). One request per search plus none for the page (the search answer carries the content).
 */
internal class WpSearchSource(
    private val http: SongTextsHttp,
    private val label: String,
    private val base: String,
    private val onlyArtist: String? = null,
    private val titleOf: (String) -> Pair<String, String>?,   // post title -> (artist, song title)
    private val read: (WpPost, String) -> SitePage?,
) : TranslationSource {
    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? {
        val wanted = if (onlyArtist != null) artists.filter { BookTranslations.key(it) == BookTranslations.key(onlyArtist) } else artists
        if (wanted.isEmpty()) return emptyList()
        val keys = wanted.map { BookTranslations.key(it) }.toSet()
        val reply = http.site("$base/wp-json/wp/v2/posts?search=${enc(wanted.first() + " " + track.title)}&per_page=10&_fields=id,slug,title,content,link")
        val body = when (reply) {
            is SongTextsHttp.Reply.Body -> reply.text
            SongTextsHttp.Reply.NotFound -> return emptyList()
            SongTextsHttp.Reply.Failed -> return null
        }
        val posts = parseWpPosts(body) ?: return null
        val key = BookTranslations.key(track.title)
        for (post in posts) {
            val (artist, title) = titleOf(post.title) ?: continue
            if (BookTranslations.key(title) != key || BookTranslations.key(artist) !in keys) continue
            val page = read(post, base) ?: continue
            return listOf(FoundTranslation(label, toSong(page, label)))
        }
        return emptyList()
    }
}

// ---------------------------------------------------------------- readers (ports of fansites.py)

private fun titleDash(t: String): Pair<String, String>? = Regex("(.+?)\\s+[–-]\\s+(.+)$").find(t)?.let { it.groupValues[2] to it.groupValues[1] }

internal val testRockTitle: (String) -> Pair<String, String>? = ::titleDash

internal fun readTestiRock(post: WpPost, base: String): SitePage? {
    val c = post.content
    val (artist, title) = titleDash(post.title) ?: return null
    val m = Regex("<div class=\"textun\">(.*?)</div>\\s*(?=<div id=\"album-full\"|<div|$)", DOT).find(c) ?: return null
    val orig = ArrayList<String?>()
    val trans = ArrayList<String?>()
    for (p in Html.paragraphs(m.groupValues[1])) {
        val bold = Regex("\\s*<strong>(.*)</strong>\\s*", DOT).matchEntire(p)
        (if (bold != null) trans else orig).apply { addAll(linesOfHtml(bold?.groupValues?.get(1) ?: p)); add(null) }
    }
    if (orig.none { it != null } || trans.none { it != null }) return null
    val credit = Regex("traduzione (?:inviata|di)[^<]*", RegexOption.IGNORE_CASE).find(c)
    return SitePage(artist, title, stanzasOf(orig), stanzasOf(trans), credit?.let { Html.clean(it.value) + " (testirock.altervista.org)" } ?: "testirock.altervista.org (post ${post.id})")
}

internal val canzoniMetalTitle: (String) -> Pair<String, String>? = { t ->
    Regex("(.+?)\\s+[–-]\\s+([^–-]+)$").find(t)?.let { it.groupValues[2].trim() to it.groupValues[1].trim() }
}

internal fun readCanzoniMetal(post: WpPost, base: String): SitePage? {
    val c = post.content
    val (artist, title) = canzoniMetalTitle(post.title) ?: return null
    val en = Regex("<div class=\"texten\"[^>]*>(.*?)</div>", DOT).find(c) ?: return null
    val it = Regex("<div class=\"textit\"[^>]*>(.*?)</div>", DOT).find(c) ?: return null
    fun side(f: String) = stanzasOf(linesOfHtml(Regex("<h3>.*?</h3>", DOT).replace(f, "")))
    val o = side(en.groupValues[1])
    val t = side(it.groupValues[1])
    if (count(o) < 3 || count(t) < 3) return null
    return SitePage(artist, title, o, t, "Traduzione da canzonimetal.altervista.org (${post.id})")
}

internal val mbMusicTitle: (String) -> Pair<String, String>? = { t ->
    Regex("(.+?)\\s+[–-]\\s+(.+?)\\s+[–-]\\s+Testo e Traduzione\\s*$", RegexOption.IGNORE_CASE).find(t)?.let { it.groupValues[1].trim() to it.groupValues[2].trim() }
}

internal fun readMbMusic(post: WpPost, base: String): SitePage? {
    val (artist, title) = mbMusicTitle(post.title) ?: return null
    val c = Html.unescape(Regex("<nav>.*?</nav>", DOT).replace(post.content, ""))
    val orig = ArrayList<String?>()
    val trans = ArrayList<String?>()
    for (p in Html.paragraphs(c)) {
        var got = 0
        for (raw in Html.lines(p)) {
            val m = Regex("\\s*<strong>(.*?)</strong>\\s*(?:&nbsp;|\\s)*[–-]\\s*(.+)$", DOT).find(raw)
            if (m != null && m.range.first == 0 && Html.plain(m.groupValues[1]).isNotEmpty() && Html.plain(m.groupValues[2]).isNotEmpty()) {
                orig += Html.plain(m.groupValues[1]); trans += Html.plain(m.groupValues[2]); got++
            }
        }
        if (got > 0) { orig += null; trans += null }
    }
    if (orig.count { it != null } < 4) return null
    return SitePage(artist, title, stanzasOf(orig), stanzasOf(trans), "Traduzione da mbmusic.it (${post.id})")
}

internal val bowieTitle: (String) -> Pair<String, String>? = { t ->
    Regex("(.+?)\\s*\\|\\s*Testo e Traduzione", RegexOption.IGNORE_CASE).find(t)?.let { "David Bowie" to it.groupValues[1].trim() }
}

internal fun readBowie(post: WpPost, base: String): SitePage? {
    val c = Html.unescape(post.content)
    val cols = Regex("<div class=\"wp-block-column[^\"]*\">(.*?)</div>", DOT).findAll(c).map { it.groupValues[1] }.toList()
    val (artist, title) = bowieTitle(post.title) ?: return null
    if (cols.size < 2) return null
    val sup = Regex("<sup[^>]*>(?:<strong>)?(\\d+)(?:</strong>)?</sup>")
    fun side(frag: String, withMarks: Boolean): List<List<SourceLine>> {
        val stanzas = ArrayList<List<SourceLine>>()
        for (p in Html.paragraphs(frag)) {
            if (Regex("\\s*<em>.*?</em>\\s*", DOT).matches(p) && Html.plain(p).length < 60) continue   // "(David Bowie)" credit line
            val cur = ArrayList<SourceLine>()
            for (raw in Html.lines(p)) {
                val ids = ArrayList<String>()
                val anchors = ArrayList<String>()
                var text = ""
                var pos = 0
                for (m in sup.findAll(raw)) {
                    text += Html.plain(raw.substring(pos, m.range.first)); pos = m.range.last + 1
                    if (withMarks) { ids += "n${m.groupValues[1]}"; anchors += text.split(" ").filter { it.isNotEmpty() }.takeLast(5).joinToString(" ") }
                }
                text = Html.clean(text + Html.plain(raw.substring(pos)))
                if (text.isNotEmpty()) cur += SourceLine(text, ids, anchors)
            }
            if (cur.isNotEmpty()) stanzas += cur
        }
        return stanzas
    }
    val o = side(cols[0], false)
    val t = side(cols[1], true)
    if (count(o) < 3 || count(t) < 3) return null
    val rest = c.substring(c.indexOf(cols[1]) + cols[1].length)
    val comments = LinkedHashMap<String, String>()
    val essay = ArrayList<String>()
    for (p in Html.paragraphs(rest)) {
        val m = Regex("\\s*<sup[^>]*>(?:<strong>)?(\\d+)(?:</strong>)?</sup>(.*)", DOT).matchEntire(p)
        if (m != null) comments["n${m.groupValues[1]}"] = Html.plain(m.groupValues[2]) else if (Html.plain(p).isNotEmpty()) essay += Html.plain(p)
    }
    return SitePage(artist, title, o, t, "Traduzione da davidbowieitalia.it (${post.id})", essay.joinToString("\n\n"), comments)
}

/** tradurrecanzoni.it posts: "Title – Artist: testo e traduzione", "a cura di X", then two columns (original | Italian). */
internal fun readTradurreCanzoni(post: WpPost, base: String): SitePage? {
    val m = Regex("(.+?)\\s+[–-]\\s+(.+?):\\s*testo").find(post.title) ?: return null
    val rows = Regex("<div class=\"wp-block-columns[^>]*>").split(post.content)
    val paragraphs = if (rows.size > 2) Html.paragraphs(rows[2]) else emptyList()
    if (paragraphs.size < 2) return null
    fun song(raw: String): List<List<SourceLine>> {
        val out = ArrayList<List<SourceLine>>()
        var cur = ArrayList<SourceLine>()
        for (line in Html.lines(raw)) {
            val t = Html.plain(line)
            if (t.isNotEmpty()) cur += SourceLine(t) else if (cur.isNotEmpty()) { out += cur; cur = ArrayList() }
        }
        if (cur.isNotEmpty()) out += cur
        return out
    }
    val o = song(paragraphs[0])
    val t = song(paragraphs[1])
    if (o.isEmpty() || t.isEmpty()) return null
    val credit = Regex("a cura di\\s+([^<]+)").find(post.content)?.let { Html.clean(it.groupValues[1]) }
    val who = if (credit != null) "Traduzione di $credit" else "Traduzione"
    return SitePage(m.groupValues[2], m.groupValues[1], o, t, "$who (tradurrecanzoni.it, post ${post.id})")
}

internal val tradurreTitle: (String) -> Pair<String, String>? = { t ->
    Regex("(.+?)\\s+[–-]\\s+(.+?):\\s*testo").find(t)?.let { it.groupValues[2] to it.groupValues[1] }
}
