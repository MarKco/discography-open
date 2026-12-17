package com.ilsecondodasinistra.discography.core.catalog

import java.text.Normalizer

/** One line of a translation page: its text, the ids of the notes whose mark sits on it and the words each of them comments on. */
class SourceLine(val text: String, val noteIds: List<String> = emptyList(), val anchors: List<String> = emptyList())

/**
 * A song as a translation site gives it: the original and the Italian, as stanzas of lines, plus the translator's notes ([comments]: id → text) and the notes of
 * the whole song ([generalNotes]). [original] may be null (a site with only the Italian text): the app's own lyrics then stand in for it.
 */
class SourceSong(
    val title: String,
    val original: List<List<SourceLine>>?,
    val italian: List<List<SourceLine>>,
    val comments: Map<String, String> = emptyMap(),
    val generalNotes: List<String> = emptyList(),
)

/** The result of laying a [SourceSong] over the lyrics of a track: [version] is what the app reads, [original] replaces the lyrics when it is not null. */
class Placement(val version: TranslationVersionDto, val original: String?, val lines: Int, val uncovered: Int, val unplaced: Int, val passages: Int, val synthetic: Boolean = false)

/**
 * Port of `place()` of `tools/translations/build_translation.py`: lays a translated song over the lines of the lyrics the app shows (the same as `parseLrc` /
 * `plainLines` of core:model), so that the "follow the song" clock works with it. The original of the site is aligned with the lyrics word by word (a global
 * alignment, so repeated lines stay in order); the Italian lines that go with the matched lines become a chunk. Pure, tested.
 */
object TranslationPlacer {
    /** 'strict' = a clean placement, 'approximate' = at least half of the lines covered (a warning goes above it), null = left alone. [partial] = a book that quotes some verses. */
    enum class Tier { Strict, Approximate }

    fun tier(p: Placement, partial: Boolean = false): Tier? {
        // Without the site's own original nothing tells the lines apart: a translation that stayed one big block is of no use.
        if (p.synthetic && p.passages < maxOf(3.0, 0.3 * p.lines)) return null
        if (p.uncovered <= maxOf(2.0, 0.05 * p.lines) && p.unplaced == 0 && !(p.passages < 2 && p.lines > 8)) return Tier.Strict
        if (partial && p.lines - p.uncovered >= 3 && p.unplaced == 0) return Tier.Approximate
        return if (p.uncovered <= APPROX_UNCOVERED * p.lines) Tier.Approximate else null
    }

    private const val APPROX_UNCOVERED = 0.5

    fun words(text: String): List<String> {
        val t = Normalizer.normalize(text.lowercase().replace('’', '\''), Normalizer.Form.NFKD)
        val sb = StringBuilder()
        for (c in t) if (Character.getType(c) != Character.NON_SPACING_MARK.toInt()) sb.append(c)
        return WORD.findAll(sb).map { it.value }.toList()
    }

    private val WORD = Regex("[a-z0-9]+")

    /** [linesOfTrack] = the lines the app shows for the track (null = no text). [allowReplace]: the site's own text may replace the lyrics. */
    fun place(song: SourceSong, linesOfTrack: List<String>?, allowReplace: Boolean, label: String): Placement? {
        var src = song
        val synthetic = song.original == null
        if (synthetic) {
            // The site has only the Italian: the app's own lyrics stand in for the original, stanza by stanza (blank lines), if the line counts are alike.
            val lines0 = linesOfTrack ?: return null
            val stanzas = ArrayList<List<SourceLine>>()
            var cur = ArrayList<SourceLine>()
            for (l in lines0) { if (l.isNotBlank()) cur += SourceLine(l) else if (cur.isNotEmpty()) { stanzas += cur; cur = ArrayList() } }
            if (cur.isNotEmpty()) stanzas += cur
            val own = stanzas.sumOf { it.size }
            val theirs = song.italian.sumOf { it.size }
            if (own == 0 || theirs.toDouble() / own !in 0.6..1.6) return null
            src = SourceSong(song.title, stanzas, song.italian, song.comments, song.generalNotes)
        }
        val en = src.original ?: return null
        val units = makeUnits(src)
        if (units.isEmpty()) return null
        var originalText: String? = null
        var lines = linesOfTrack
        if (lines == null) {
            if (!allowReplace) return null
            originalText = textOf(en)
            lines = plainLineTexts(originalText)
        }
        matchUnits(units, lines)
        val found = units.count { it.lines.isNotEmpty() }
        val broken = originalText == null && lines.count { it.isNotBlank() } <= 3 && units.size > 6
        if (originalText == null && (found < 0.6 * units.size || broken)) {
            if (!allowReplace && !broken) return null
            originalText = textOf(en)
            lines = plainLineTexts(originalText)
            matchUnits(units, lines)
        }
        var (chunks, unplaced) = layOut(units, lines)
        chunks = fillRepeats(chunks, lines)
        val nonBlank = lines.indices.filter { lines[it].isNotBlank() }
        val covered = chunks.flatMapTo(HashSet()) { (it.lo..it.hi) }
        val missing = nonBlank.filter { it !in covered }
        val version = TranslationVersionDto(
            label = label,
            title = song.title,
            chunks = chunks.map { c -> TranslationChunkDto(c.lo, c.hi - c.lo + 1, c.italian, c.notes.map { TranslatorNoteDto(it.on, it.text) }) },
            notes = song.generalNotes.map { TranslatorNoteDto("", it) },
        )
        return Placement(version, originalText, lines.size, missing.size, unplaced.size, chunks.size, synthetic)
    }

    // ---------------------------------------------------------------- units

    private class Note(val on: String, val text: String)

    private class Unit(val en: List<String>, val it: List<String>, val notes: List<Note>) {
        var lines: List<Int> = emptyList()
    }

    private class Chunk(var lo: Int, var hi: Int, val italian: MutableList<String>, val notes: MutableList<Note>, val guess: Boolean = false, val repeat: Boolean = false)

    private fun textOf(stanzas: List<List<SourceLine>>) = stanzas.joinToString("\n\n") { s -> s.joinToString("\n") { it.text } }

    private fun plainLineTexts(text: String): List<String> = text.replace("\r\n", "\n").trim().split('\n').map { it.trimEnd() }

    private fun makeUnits(song: SourceSong): List<Unit> {
        val en = song.original ?: return emptyList()
        fun notes(vararg lines: List<SourceLine>): List<Note> = lines.flatMap { group ->
            group.flatMap { l -> l.noteIds.zip(l.anchors).mapNotNull { (id, anchor) -> song.comments[id]?.takeIf { it.isNotBlank() }?.let { Note(anchor, it) } } }
        }
        val units = ArrayList<Unit>()
        for ((enGroup, itGroup) in groupStanzas(en, song.italian)) {
            val enLines = enGroup.flatten()
            val itLines = itGroup.flatten()
            if (enGroup.size == itGroup.size && enGroup.indices.all { enGroup[it].size == itGroup[it].size }) {
                for (k in enGroup.indices) for (j in enGroup[k].indices) {
                    units += Unit(listOf(enGroup[k][j].text), listOf(itGroup[k][j].text), notes(listOf(enGroup[k][j]), listOf(itGroup[k][j])))
                }
            } else if (enLines.size == itLines.size) {
                for (j in enLines.indices) units += Unit(listOf(enLines[j].text), listOf(itLines[j].text), notes(listOf(enLines[j]), listOf(itLines[j])))
            } else if (enLines.isNotEmpty() && itLines.isNotEmpty()) {
                units += Unit(enLines.map { it.text }, itLines.map { it.text }, notes(enLines, itLines))
            }
        }
        return units
    }

    /** The translator may have split or joined some stanzas: aligns them by the least difference in the number of lines (1:1, 1:2, 2:1, 2:2 at a time). */
    private fun <T> groupStanzas(en: List<List<T>>, it: List<List<T>>): List<Pair<List<List<T>>, List<List<T>>>> {
        val n = en.size
        val m = it.size
        val ln = en.map { s -> s.size }
        val lm = it.map { s -> s.size }
        val inf = 1_000_000_000.0
        val best = Array(n + 1) { DoubleArray(m + 1) { inf } }
        val back = Array(n + 1) { arrayOfNulls<IntArray>(m + 1) }
        best[0][0] = 0.0
        val moves = arrayOf(intArrayOf(1, 1), intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(2, 2), intArrayOf(1, 0), intArrayOf(0, 1))
        for (i in 0..n) for (j in 0..m) {
            if (best[i][j] >= inf) continue
            for ((di, dj) in moves.map { it[0] to it[1] }) {
                val a = i + di
                val b = j + dj
                if (a > n || b > m) continue
                var cost = Math.abs(ln.subList(i, a).sum() - lm.subList(j, b).sum()) + if (di == 1 && dj == 1) 0.0 else 1.5
                if ((di == 1 && dj == 0) || (di == 0 && dj == 1)) cost += 4
                if (best[i][j] + cost < best[a][b]) {
                    best[a][b] = best[i][j] + cost
                    back[a][b] = intArrayOf(i, j)
                }
            }
        }
        if (best[n][m] >= inf) return listOf(en to it)
        val out = ArrayList<Pair<List<List<T>>, List<List<T>>>>()
        var a = n
        var b = m
        while (a != 0 || b != 0) {
            val (i, j) = back[a][b] ?: return listOf(en to it)
            out += en.subList(i, a) to it.subList(j, b)
            a = i
            b = j
        }
        return out.reversed()
    }

    // ---------------------------------------------------------------- matching

    private fun matchUnits(units: List<Unit>, lines: List<String>) {
        val a = ArrayList<String>()
        val owner = ArrayList<Int>()
        units.forEachIndexed { ui, u -> for (line in u.en) for (w in words(line)) { a += w; owner += ui } }
        val b = ArrayList<String>()
        val lineOf = ArrayList<Int>()
        lines.forEachIndexed { li, line -> for (w in words(line)) { b += w; lineOf += li } }
        val hits = List(units.size) { HashSet<Int>() }
        val count = IntArray(units.size)
        for ((ai, bi, size) in matchingBlocks(a, b)) {
            for (k in 0 until size) {
                if (size == 1 && a[ai].length < 4) continue // a lone short word is too weak to place a line
                hits[owner[ai + k]].add(lineOf[bi + k])
                count[owner[ai + k]]++
            }
        }
        units.forEachIndexed { ui, u ->
            val total = u.en.sumOf { words(it).size }
            u.lines = if (total > 0 && count[ui].toDouble() / total >= 0.4) hits[ui].sorted() else emptyList()
        }
    }

    /** Python's difflib.SequenceMatcher(autojunk=False).get_matching_blocks(): the longest block first (earliest in a, then in b), then recursively left and right. */
    internal fun matchingBlocks(a: List<String>, b: List<String>): List<Triple<Int, Int, Int>> {
        val out = ArrayList<Triple<Int, Int, Int>>()
        val queue = ArrayDeque<IntArray>()
        queue.add(intArrayOf(0, a.size, 0, b.size))
        val index = HashMap<String, MutableList<Int>>()
        b.forEachIndexed { j, w -> index.getOrPut(w) { ArrayList() }.add(j) }
        while (queue.isNotEmpty()) {
            val (alo, ahi, blo, bhi) = queue.removeLast()
            var besti = alo
            var bestj = blo
            var bestsize = 0
            var j2len = HashMap<Int, Int>()
            for (i in alo until ahi) {
                val newlen = HashMap<Int, Int>()
                for (j in index[a[i]].orEmpty()) {
                    if (j < blo) continue
                    if (j >= bhi) break
                    val k = (j2len[j - 1] ?: 0) + 1
                    newlen[j] = k
                    if (k > bestsize) { besti = i - k + 1; bestj = j - k + 1; bestsize = k }
                }
                j2len = newlen
            }
            if (bestsize > 0) {
                out += Triple(besti, bestj, bestsize)
                if (alo < besti && blo < bestj) queue.add(intArrayOf(alo, besti, blo, bestj))
                if (besti + bestsize < ahi && bestj + bestsize < bhi) queue.add(intArrayOf(besti + bestsize, ahi, bestj + bestsize, bhi))
            }
        }
        out.sortBy { it.first }
        // Adjacent blocks are joined, as difflib does.
        val joined = ArrayList<Triple<Int, Int, Int>>()
        for (blk in out) {
            val last = joined.lastOrNull()
            if (last != null && last.first + last.third == blk.first && last.second + last.third == blk.second) joined[joined.size - 1] = Triple(last.first, last.second, last.third + blk.third)
            else joined += blk
        }
        return joined
    }

    // ---------------------------------------------------------------- lay-out

    private fun layOut(units: List<Unit>, lines: List<String>): Pair<List<Chunk>, List<Unit>> {
        val chunks = ArrayList<Chunk>()
        val chunkOf = HashMap<Int, Int>()
        units.forEachIndexed { ui, u ->
            if (u.lines.isEmpty()) return@forEachIndexed
            val lo = u.lines.first()
            val hi = u.lines.last()
            val last = chunks.lastOrNull()
            if (last != null && lo <= last.hi) {
                last.hi = maxOf(last.hi, hi)
                last.italian += u.it
                last.notes += u.notes
            } else chunks += Chunk(lo, hi, u.it.toMutableList(), u.notes.toMutableList())
            chunkOf[ui] = chunks.size - 1
        }
        val unplaced = ArrayList<Unit>()
        val extra = ArrayList<Chunk>()
        var run = ArrayList<Unit>()
        var prev = -1
        units.forEachIndexed { ui, u ->
            val c = chunkOf[ui]
            if (c != null) {
                if (run.isNotEmpty()) { extra += fillGap(run, prev, c, chunks, lines, unplaced); run = ArrayList() }
                prev = c
            } else run += u
        }
        if (run.isNotEmpty()) extra += fillGap(run, prev, chunks.size, chunks, lines, unplaced)
        return (chunks + extra).sortedBy { it.lo } to unplaced
    }

    private fun fillGap(group: List<Unit>, before: Int, after: Int, chunks: List<Chunk>, lines: List<String>, unplaced: MutableList<Unit>): List<Chunk> {
        val lo = if (before >= 0) chunks[before].hi + 1 else 0
        val hi = if (after < chunks.size) chunks[after].lo - 1 else lines.size - 1
        val free = (lo..hi).filter { it in lines.indices && lines[it].isNotBlank() }
        if (free.isEmpty()) { unplaced += group; return emptyList() }
        val per = maxOf(1, free.size / group.size)
        val out = ArrayList<Chunk>()
        var pos = 0
        group.forEachIndexed { gi, u ->
            val part = if (gi < group.size - 1) free.drop(pos).take(per) else free.drop(pos)
            pos += per
            if (part.isNotEmpty()) out += Chunk(part.first(), part.last(), u.it.toMutableList(), u.notes.toMutableList(), guess = true) else unplaced += u
        }
        return out
    }

    private fun fillRepeats(chunks: List<Chunk>, lines: List<String>): List<Chunk> {
        val covered = HashSet<Int>()
        chunks.forEach { covered.addAll(it.lo..it.hi) }
        val norm = lines.map { words(it).joinToString(" ") }
        val added = ArrayList<Chunk>()
        var i = 0
        while (i < lines.size) {
            if (i in covered || lines[i].isBlank()) { i++; continue }
            var j = i
            while (j < lines.size && j !in covered) j++
            val run = norm.subList(i, j)
            for (k in chunks.indices) {
                var acc = 0
                val seq = ArrayList<Chunk>()
                for (c in chunks.drop(k)) { seq += c; acc += c.hi - c.lo + 1; if (acc >= run.size) break }
                if (acc != run.size) continue
                val said = seq.flatMap { c -> (c.lo..c.hi).map { norm[it] } }
                if (said == run && run.any { it.isNotEmpty() }) {
                    var off = i
                    for (c in seq) { val n = c.hi - c.lo + 1; added += Chunk(off, off + n - 1, c.italian.toMutableList(), ArrayList(), repeat = true); off += n }
                    break
                }
            }
            i = j
        }
        return (chunks + added).sortedBy { it.lo }
    }
}
