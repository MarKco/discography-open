package com.ilsecondodasinistra.discography.core.data.songtexts

import com.ilsecondodasinistra.discography.core.catalog.SourceLine
import com.ilsecondodasinistra.discography.core.catalog.SourceSong
import com.ilsecondodasinistra.discography.core.data.BookTranslations
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private val DOT = RegexOption.DOT_MATCHES_ALL

private fun two(label: String, page: SitePage) = FoundTranslation(
    label,
    SourceSong("", page.original, page.italian, page.comments, listOfNotNull(page.essay.takeIf { it.isNotBlank() }?.let { "Commento di $label\n\n$it" }, page.credit)),
)

private fun keysOf(vararg names: String) = names.map { BookTranslations.key(it) }.toSet()

/** Idioteque (idioteque.it, Radiohead): the whole list of pages is read once (a few requests) and kept for the life of the process. */
internal class IdiotequeSource(private val http: SongTextsHttp) : TranslationSource {
    private val gate = Mutex()
    private var pages: List<WpPost>? = null

    private suspend fun load(): List<WpPost>? = gate.withLock {
        pages?.let { return it }
        val all = ArrayList<WpPost>()
        for (page in 1..5) {
            val reply = http.site("https://www.idioteque.it/wp-json/wp/v2/pages?parent=62&per_page=100&page=$page&_fields=id,title,content,link")
            val batch = (reply as? SongTextsHttp.Reply.Body)?.let { parseWpPosts(it.text) } ?: if (reply == SongTextsHttp.Reply.NotFound) emptyList() else return null
            all += batch
            if (batch.size < 100) break
        }
        pages = all
        all
    }

    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? {
        if (artists.none { BookTranslations.key(it) == "radiohead" }) return emptyList()
        val list = load() ?: return null
        val key = BookTranslations.key(track.title)
        for (post in list) {
            if (BookTranslations.key(post.title) != key) continue
            val c = Html.unescape(post.content)
            val blocks = Regex("\\[vc_column_text\\](.*?)\\[/vc_column_text\\]", DOT).findAll(c).map { it.groupValues[1] }.toList()
            if (blocks.size < 2) continue
            val sides = blocks.take(2).map { b -> linesOfHtml(b).dropWhile { it == null } }
            val (orig0, trans0) = sides
            if (orig0.count { it != null } < 3 || trans0.count { it != null } < 3) continue
            val orig = if (orig0.firstOrNull()?.lowercase() == post.title.lowercase()) orig0.drop(1) else orig0
            return listOf(two("Idioteque", SitePage("radiohead", post.title, stanzasOf(orig), stanzasOf(trans0.drop(1)), "Traduzione da idioteque.it (${post.id})")))
        }
        return emptyList()
    }
}

/** neilyoungtradotto.com (Blogger): the blog's own search (`feeds/posts/default?q=`); a post "English / Italian title" has the original, "* * * *", then the Italian. */
internal class NeilYoungSource(private val http: SongTextsHttp) : TranslationSource {
    private val artists = keysOf("Neil Young", "Crosby, Stills, Nash & Young", "Neil Young & Crazy Horse", "Neil Young Crazy Horse", "Crosby Stills Nash and Young", "Buffalo Springfield")

    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? {
        if (artists.none { BookTranslations.key(it) in this.artists }) return emptyList()
        val reply = http.site("http://www.neilyoungtradotto.com/feeds/posts/default?q=${enc(track.title)}&alt=json&max-results=10")
        val body = when (reply) {
            is SongTextsHttp.Reply.Body -> reply.text
            SongTextsHttp.Reply.NotFound -> return emptyList()
            SongTextsHttp.Reply.Failed -> return null
        }
        val entries = runCatching { Json.parseToJsonElement(body).jsonObject["feed"]?.jsonObject?.get("entry")?.jsonArray }.getOrNull() ?: return emptyList()
        val key = BookTranslations.key(track.title)
        for (e in entries) {
            val o = e as? JsonObject ?: continue
            val title = o["title"]?.jsonObject?.get("\$t")?.jsonPrimitive?.contentOrNull ?: continue
            val content = o["content"]?.jsonObject?.get("\$t")?.jsonPrimitive?.contentOrNull ?: continue
            val link = o["link"]?.jsonArray?.firstOrNull { (it as? JsonObject)?.get("rel")?.jsonPrimitive?.contentOrNull == "alternate" }?.jsonObject?.get("href")?.jsonPrimitive?.contentOrNull.orEmpty()
            if (BookTranslations.key(Html.unescape(title).split(" / ")[0]) != key || "* * * *" !in content) continue
            val first = Regex("-{10,}|<hr").split(content)[0]
            val head = first.substringBefore("* * * *")
            val tail = first.substringAfter("* * * *")
            val orig = linesOfHtml(head).dropWhile { it == null }
            val trans = linesOfHtml(tail).dropWhile { it == null }
            if (orig.count { it != null } < 3 || trans.count { it != null } < 3) continue
            return listOf(two("Neil Young Tradotto", SitePage("neil young", title, stanzasOf(orig), stanzasOf(trans), "Traduzione da neilyoungtradotto.com ($link)")))
        }
        return emptyList()
    }
}

/** La Corte dei Miracoli (Pink Floyd, Roger Waters): a JSON API, albums then one row per song (English | Italian html); read once per process for the artists asked. */
internal class PinkFloydSource(private val http: SongTextsHttp) : TranslationSource {
    private val gate = Mutex()
    private var albums: List<JsonObject>? = null
    private val rows = HashMap<String, List<JsonObject>>()
    private val api = "https://pinkfloyd.lacortedeimiracoli.com/service/api/v1"

    private suspend fun json(url: String): JsonArray? = ((http.site(url) as? SongTextsHttp.Reply.Body)?.text)?.let { runCatching { Json.parseToJsonElement(it).jsonArray }.getOrNull() }

    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? = gate.withLock {
        val wanted = artists.map { BookTranslations.key(it) }.toSet()
        if (wanted.none { it in setOf("pink floyd", "roger waters", "david gilmour", "syd barrett") }) return@withLock emptyList()
        val all = albums ?: (json("$api/album") ?: return null).map { it.jsonObject }.also { albums = it }
        val key = BookTranslations.key(track.title)
        for (a in all) {
            val author = a["album_author"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (a["album_translate"]?.jsonPrimitive?.contentOrNull != "1" || a["album_identify"]?.jsonPrimitive?.contentOrNull.isNullOrEmpty()) continue
            if (BookTranslations.key(author.substringBefore(",")) !in wanted) continue
            val id = a["album_ID"]?.jsonPrimitive?.contentOrNull ?: continue
            val list = rows[id] ?: (json("$api/traduzioni/$id") ?: return null).map { it.jsonObject }.also { rows[id] = it }
            for (row in list) {
                val eng = row["song_eng"]?.jsonPrimitive?.contentOrNull ?: continue
                val ita = row["song_ita"]?.jsonPrimitive?.contentOrNull ?: continue
                val title = Regex("<h3[^>]*>(.*?)</h3>", DOT).find(eng)?.let { Html.plain(it.groupValues[1]) } ?: continue
                if (BookTranslations.key(title) != key) continue
                fun side(h: String) = stanzasOf(linesOfHtml(Regex("//.*?//|\\[\\[.*?\\]\\]|\\*\\*.*?\\*\\*", DOT).replace(Regex("<h3[^>]*>.*?</h3>", DOT).replace(h, ""), "")))
                val o = side(eng)
                val t = side(ita)
                if (o.sumOf { it.size } < 3 || t.sumOf { it.size } < 3) continue
                val albumTitle = a["album_title"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase().replaceFirstChar { it.uppercase() }
                return@withLock listOf(two("La Corte dei Miracoli", SitePage(author, title, o, t, "Traduzione da La Corte dei Miracoli (pinkfloyd.lacortedeimiracoli.com, album $albumTitle)")))
            }
        }
        emptyList()
    }
}
