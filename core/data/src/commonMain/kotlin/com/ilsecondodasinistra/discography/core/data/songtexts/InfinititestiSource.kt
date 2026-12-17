package com.ilsecondodasinistra.discography.core.data.songtexts

import com.ilsecondodasinistra.discography.core.catalog.SourceLine
import com.ilsecondodasinistra.discography.core.catalog.SourceSong
import com.ilsecondodasinistra.discography.core.data.BookTranslations
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder

/** A WordPress post as the REST answer gives it (`id`, rendered title, rendered content). */
internal class WpPost(val id: String, val title: String, val content: String)

/** What the site readers need from a page fetcher: [site] (a paced, polite GET). */
internal fun parseWpPosts(body: String): List<WpPost>? {
    val root = runCatching { Json.parseToJsonElement(body) }.getOrNull() as? JsonArray ?: return null
    return root.mapNotNull { e ->
        val o = e as? JsonObject ?: return@mapNotNull null
        val id = o["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        val title = o["title"]?.jsonObject?.get("rendered")?.jsonPrimitive?.contentOrNull ?: ""
        val content = o["content"]?.jsonObject?.get("rendered")?.jsonPrimitive?.contentOrNull ?: ""
        WpPost(id, Html.clean(Html.unescape(title)), content)
    }
}

internal fun enc(s: String): String = URLEncoder.encode(s, Charsets.UTF_8.name())

/**
 * infinititesti.com: original, Italian translation and numbered notes in one post (see tools/translations/infinititesti_read.py). The site's own search
 * (`wp-json/wp/v2/posts?search=`) finds the post by artist and title; only a post whose title says "(testo e traduzione)" with the SAME artist and title counts.
 */
internal class InfinititestiSource(private val http: SongTextsHttp) : TranslationSource {
    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? {
        val wanted = artists.map { BookTranslations.key(it) }.toSet()
        val query = enc("${artists.first()} ${track.title}")
        val reply = http.site("https://www.infinititesti.com/wp-json/wp/v2/posts?search=$query&per_page=8&_fields=id,slug,title,content")
        val body = when (reply) {
            is SongTextsHttp.Reply.Body -> reply.text
            SongTextsHttp.Reply.NotFound -> return emptyList()
            SongTextsHttp.Reply.Failed -> return null
        }
        val posts = parseWpPosts(body) ?: return null
        val key = BookTranslations.key(track.title)
        return posts.mapNotNull { post ->
            val m = TITLE.matchEntire(post.title) ?: return@mapNotNull null
            val tail = m.groupValues[3].ifEmpty { m.groupValues[4] }
            if ("traduzione" !in tail || "inglese" in tail) return@mapNotNull null
            if (BookTranslations.key(m.groupValues[1]) !in wanted || BookTranslations.key(m.groupValues[2]) != key) return@mapNotNull null
            val page = readInfinititesti(post) ?: return@mapNotNull null
            FoundTranslation("Infinititesti", page)
        }.take(1)
    }

    private companion object {
        val TITLE = Regex("(.+?)\\s+[–-]\\s+(.+?)\\s*(?:\\((testo[^)]*)\\)|:\\s*(testo.*))\\s*$")
    }
}

private val HEADING = Regex("<h[1-6][^>]*>(.*?)</h[1-6]>", RegexOption.DOT_MATCHES_ALL)
private val MARK = Regex("\\s*\\((\\d{1,2})\\)")
private const val ANCHOR_WORDS = 5

private fun sectionsOf(content0: String): Map<String, String> {
    var content = Regex("<script.*?</script>|<div id=\"infin.*?</div>|<!--.*?-->", RegexOption.DOT_MATCHES_ALL).replace(content0, "")
    content = Regex("<p[^>]*>\\s*<strong>\\s*(Testo|Traduzione|Note)\\.?\\s*</strong>\\s*</p>").replace(content, "<h3>$1.</h3>")
    val out = LinkedHashMap<String, String>()
    var cur: String? = null
    var pos = 0
    for (m in HEADING.findAll(content)) {
        if (cur != null) out[cur] = out.getOrElse(cur) { "" } + content.substring(pos, m.range.first)
        cur = Html.plain(m.groupValues[1]).trimEnd('.').trim()
        out.getOrPut(cur) { "" }
        pos = m.range.last + 1
    }
    if (cur != null) out[cur] = out.getOrElse(cur) { "" } + content.substring(pos)
    return out
}

private fun linesOf(section: String): MutableList<MutableList<String>> {
    val stanzas = ArrayList<MutableList<String>>()
    for (p in Html.paragraphs(section)) {
        val lines = Html.lines(p).map { Html.plain(it) }.filter { it.isNotEmpty() }.toMutableList()
        if (lines.isNotEmpty()) stanzas += lines
    }
    return stanzas
}

private fun stripQuotes(stanzas: MutableList<MutableList<String>>): MutableList<MutableList<String>> {
    if (stanzas.isNotEmpty() && stanzas[0].isNotEmpty()) stanzas[0][0] = stanzas[0][0].replace(Regex("^[“\"«]\\s*"), "")
    if (stanzas.isNotEmpty() && stanzas.last().isNotEmpty()) stanzas.last()[stanzas.last().size - 1] = stanzas.last().last().replace(Regex("\\s*[”\"»]\\.?$"), "")
    return stanzas
}

private fun commentaryOf(content0: String): String {
    val content = Regex("<script.*?</script>|<div id=\"infin.*?</div>|<!--.*?-->", RegexOption.DOT_MATCHES_ALL).replace(content0, "")
    val m = Regex("Significato e citazioni\\.?").find(content) ?: return ""
    var body = content.substring(m.range.last + 1)
    Regex("InfinitiTesti Edizioni|Per segnalare errori").find(body)?.let { body = body.substring(0, it.range.first) }
    val out = ArrayList<String>()
    for (x in Regex("<(h[1-6]|p)[^>]*>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL).findAll(body)) {
        val text = Html.plain(x.groupValues[2])
        if (text.isEmpty() || Regex("InfinitiTesti\\.?$").containsMatchIn(text) || text.startsWith("Scheda brano") || text.startsWith("Rassegne")) continue
        out += text
    }
    return out.joinToString("\n\n")
}

/** Port of `infinititesti_read.read`. Null when the post has no usable pair of texts. */
internal fun readInfinititesti(post: WpPost): SourceSong? {
    val sec = sectionsOf(post.content)
    if ("Testo" !in sec || "Traduzione" !in sec) return null
    val original = stripQuotes(linesOf(sec.getValue("Testo")))
    var translated = stripQuotes(linesOf(sec.getValue("Traduzione")))
    var credit = ""
    val creditRe = Regex("\\(?\\s*Traduzione (?:a cura di|di)\\s+(.*?)\\s*\\)?\\.?$")
    val creditAt = translated.indices.firstNotNullOfOrNull { i -> creditRe.matchEntire(translated[i].joinToString(" "))?.let { i to it.groupValues[1] } }
    if (creditAt != null) {
        credit = creditAt.second
        translated = translated.subList(0, creditAt.first).toMutableList()
    } else {
        val j = translated.indexOfFirst { it[0].startsWith("Album:") || it[0].startsWith("Per altri testi") || it[0].startsWith("Per segnalare") }
        if (j >= 0) translated = translated.subList(0, j).toMutableList()
    }
    translated = stripQuotes(translated)
    val comments = LinkedHashMap<String, String>()
    sec["Note"]?.let { notes ->
        var number: String? = null
        for (p in Html.paragraphs(notes)) {
            val m = Regex("^\\s*<strong>\\s*\\((\\d{1,2})\\)\\s*</strong>(.*)$", RegexOption.DOT_MATCHES_ALL).matchEntire(p)
            if (m != null) {
                number = m.groupValues[1]
                comments[number] = Html.plain(m.groupValues[2])
            } else if (number != null && Html.plain(p).isNotEmpty()) comments[number] = comments.getValue(number) + "\n" + Html.plain(p)
        }
    }
    var title = ""
    if (translated.isNotEmpty() && translated[0].size == 1 && translated[0][0].length <= 70 && (translated.size > original.size || (original.isNotEmpty() && original[0].size > 1))) {
        title = Html.clean(MARK.replace(translated.removeAt(0)[0], ""))
    }
    val ids = LinkedHashMap<String, String>()
    fun song(stanzas: List<List<String>>): List<List<SourceLine>> = stanzas.mapNotNull { st ->
        val cur = st.mapNotNull { text ->
            val noteIds = ArrayList<String>()
            val anchors = ArrayList<String>()
            for (m in MARK.findAll(text)) if (m.groupValues[1] in comments) {
                noteIds += "${post.id}#${m.groupValues[1]}"
                anchors += Html.clean(MARK.replace(text.substring(0, m.range.first), "")).split(" ").takeLast(ANCHOR_WORDS).joinToString(" ")
            }
            val clean = Html.clean(MARK.replace(text, ""))
            if (clean.isEmpty()) null else SourceLine(clean, noteIds, anchors)
        }
        cur.takeIf { it.isNotEmpty() }
    }
    val o = song(original)
    val t = song(translated)
    if (o.isEmpty() || t.isEmpty()) return null
    val essay = commentaryOf(post.content)
    val who = if (credit.isNotEmpty()) "Traduzione di $credit (infinititesti.com, post ${post.id})" else "Traduzione da infinititesti.com (post ${post.id})"
    return SourceSong(
        title = title, original = o, italian = t,
        comments = comments.mapKeys { "${post.id}#${it.key}" },
        generalNotes = listOfNotNull(essay.takeIf { it.isNotBlank() }?.let { "Commento di infinititesti.com\n\n$it" }, who),
    )
}
