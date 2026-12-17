package com.ilsecondodasinistra.discography.core.model

/** One line of a song. [timeMs] = when it starts, from the start of the track (null in a text without timing). */
data class LyricLine(val timeMs: Long?, val text: String)

/** The lyrics of one track: [synced] when every line has a time, [instrumental] when there is nothing to sing. */
data class SongLyrics(val lines: List<LyricLine>, val synced: Boolean, val instrumental: Boolean = false, val title: String = "", val otherVersion: Boolean = false) {
    val isEmpty get() = lines.isEmpty()

    companion object {
        val Instrumental = SongLyrics(emptyList(), synced = false, instrumental = true)

        /** From what the catalog keeps: [lrc] (`[mm:ss.xx] line`) when synced, else [text]. Null when there is neither. */
        fun of(lrc: String?, text: String?, instrumental: Boolean, title: String = "", otherVersion: Boolean = false): SongLyrics? = when {
            !lrc.isNullOrBlank() -> parseLrc(lrc).takeIf { it.isNotEmpty() }?.let { SongLyrics(it, synced = true, title = title) }
            !text.isNullOrBlank() -> SongLyrics(plainLines(text), synced = false, title = title, otherVersion = otherVersion)
            instrumental -> Instrumental.copy(title = title)
            else -> null
        }
    }
}

private val STAMP = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
private val TAG = Regex("""^\[[A-Za-z#]+:[^\]]*]\s*$""")

/** The lines of an LRC text. A line may carry several stamps (a repeated chorus); tags (`[ar:…]`) are dropped; sorted by time. */
fun parseLrc(lrc: String): List<LyricLine> = lrc.lineSequence().flatMap { raw ->
    val line = raw.trim()
    if (line.isEmpty() || TAG.matches(line)) return@flatMap emptySequence()
    // Only stamps at the start of the line count (a "[" in the middle is part of the text).
    val times = mutableListOf<Long>()
    var pos = 0
    while (true) {
        val s = STAMP.matchAt(line, pos) ?: break
        val fraction = s.groupValues[3]
        times += s.groupValues[1].toLong() * 60_000 + s.groupValues[2].toLong() * 1000 + if (fraction.isEmpty()) 0 else (fraction + "00").take(3).toLong()
        pos = s.range.last + 1
        while (pos < line.length && line[pos] == ' ') pos++
    }
    val text = line.substring(pos).trim()
    times.asSequence().map { LyricLine(it, text) }
}.sortedBy { it.timeMs }.toList()

/** A text without timing: one line per row, a blank row is kept as an empty line (a stanza break), edges trimmed. */
fun plainLines(text: String): List<LyricLine> =
    text.replace("\r\n", "\n").trim().lines().map { LyricLine(null, it.trimEnd()) }

/**
 * The line being sung at [positionMs]: the last one that started, -1 before the first. [offsetMs] shifts the lyrics (positive = the lyrics come
 * later, i.e. the song is ahead of them). Lines without time never match.
 */
fun currentLineIndex(lines: List<LyricLine>, positionMs: Long, offsetMs: Long = 0): Int {
    val t = positionMs - offsetMs
    var found = -1
    for (i in lines.indices) {
        val at = lines[i].timeMs ?: return -1
        if (at <= t) found = i else break
    }
    return found
}

/** Steps of the lyrics' font, from small to large; the middle one is the default. */
val LYRICS_FONT_SIZES = listOf(14, 16, 18, 20, 24, 28, 34)
const val LYRICS_FONT_DEFAULT_STEP = 2

fun clampLyricsFontStep(step: Int) = step.coerceIn(0, LYRICS_FONT_SIZES.lastIndex)

/** Key of a track in the saved sync offsets. */
fun lyricsOffsetKey(releaseId: Long, position: String) = "$releaseId|$position"

/** `releaseId|position=ms;…` (only offsets ≠ 0). */
fun Map<String, Int>.encodeLyricsOffsets(): String = filterValues { it != 0 }.entries.sortedBy { it.key }.joinToString(";") { "${it.key}=${it.value}" }

fun decodeLyricsOffsets(text: String?): Map<String, Int> = text.orEmpty().split(';').mapNotNull { entry ->
    val i = entry.lastIndexOf('=')
    if (i <= 0) return@mapNotNull null
    val ms = entry.substring(i + 1).trim().toIntOrNull()?.coerceIn(-60_000, 60_000)?.takeIf { it != 0 } ?: return@mapNotNull null
    entry.substring(0, i).trim().takeIf { it.isNotEmpty() }?.let { it to ms }
}.toMap()
