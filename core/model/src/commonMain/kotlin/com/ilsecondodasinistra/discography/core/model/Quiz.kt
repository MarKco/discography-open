package com.ilsecondodasinistra.discography.core.model

/** What a question is about; the quiz screen lets the user switch categories off. */
enum class QuizCategory { Chronology, Musicians, Records, You, Lyrics }

/** Which lyric questions the quiz asks, by the nationality of the artist (see [recordNationality]): Italian artists, foreign ones. Both off = no lyric questions. */
enum class LyricsOrigin { Italian, Foreign }

/** A record of this [Nationality] is asked about when [origins] contains its origin; with both origins on every record is (unknown and mixed ones included). */
fun Nationality.isAskedWith(origins: Set<LyricsOrigin>): Boolean =
    origins.size == LyricsOrigin.entries.size || when (this) {
        Nationality.Italian -> LyricsOrigin.Italian in origins
        Nationality.Foreign -> LyricsOrigin.Foreign in origins
        else -> false
    }

/** Marker saved when [QuizCategory.Lyrics] is switched off: a save from before that category existed has neither, and then it is on. */
private const val LYRICS_OFF = "!Lyrics"

/** The categories as saved: names in the order of [QuizCategory]; `!Lyrics` says the lyrics were switched off on purpose. */
fun Set<QuizCategory>.encodeQuizCategories(origins: Set<LyricsOrigin> = LyricsOrigin.entries.toSet()): String {
    val lyricsOn = QuizCategory.Lyrics in this && origins.isNotEmpty()
    val names = QuizCategory.entries.filter { it in this && (it != QuizCategory.Lyrics || lyricsOn) }.map { it.name }
    // `!Lyrics` = no lyric questions; `!LyricsItalian` / `!LyricsForeign` = only the other origin.
    val marks = if (lyricsOn) LyricsOrigin.entries.filter { it !in origins }.map { LYRICS_OFF + it.name } else listOf(LYRICS_OFF)
    return (names + marks).joinToString(",")
}

/** Reads [encodeQuizCategories]; nothing saved (or nothing understood) = every category; a save from before the lyrics had their own category keeps them on. */
fun decodeQuizCategories(text: String?): Set<QuizCategory> {
    val tokens = text.orEmpty().split(',').map { it.trim() }
    val known = tokens.mapNotNull { name -> QuizCategory.entries.firstOrNull { it.name == name } }.toSet()
    val lyricsOff = LYRICS_OFF in tokens || LyricsOrigin.entries.all { LYRICS_OFF + it.name in tokens }
    if (known.isEmpty() && !lyricsOff) return QuizCategory.entries.toSet()
    val others = known - QuizCategory.Lyrics
    val result = if (lyricsOff) others else others + QuizCategory.Lyrics
    return result.ifEmpty { QuizCategory.entries.toSet() }
}

/** The origins of the lyric questions as saved with the categories: all of them unless marked off; none when the lyrics are off. */
fun decodeQuizLyricsOrigins(text: String?): Set<LyricsOrigin> {
    if (QuizCategory.Lyrics !in decodeQuizCategories(text)) return emptySet()
    val tokens = text.orEmpty().split(',').map { it.trim() }
    return LyricsOrigin.entries.filterTo(HashSet()) { LYRICS_OFF + it.name !in tokens }
}

/** How hard the questions are: mixed, or only the easy, medium or hard ones ([level] is the difficulty of a question, null = any). */
enum class QuizLevel(val level: Int?) { Mixed(null), Easy(0), Medium(1), Hard(2) }

/** How often a type comes up: [QUIZ_FREQUENCY_MIN]…[QUIZ_FREQUENCY_MAX] steps of ×1.5 around its usual weight, or [QUIZ_NEVER]. 0 = as usual. */
const val QUIZ_FREQUENCY_MAX = 5
const val QUIZ_FREQUENCY_MIN = -5

/** The type is never asked. */
const val QUIZ_NEVER = -6

/** [level] kept in its range ([QUIZ_NEVER] stays). */
fun clampQuizFrequency(level: Int): Int = if (level <= QUIZ_NEVER) QUIZ_NEVER else level.coerceIn(QUIZ_FREQUENCY_MIN, QUIZ_FREQUENCY_MAX)

/** One step more or less often: below [QUIZ_FREQUENCY_MIN] comes "never", and from there it goes back up. */
fun stepQuizFrequency(level: Int, delta: Int): Int = clampQuizFrequency(level + delta)

/** The levels set away from 0, as saved: `Type:level` joined by commas. */
fun Map<QuizType, Int>.encodeQuizFrequency(): String =
    QuizType.entries.mapNotNull { type -> this[type]?.let(::clampQuizFrequency)?.takeIf { it != 0 }?.let { "${type.name}:$it" } }.joinToString(",")

/** Reads [encodeQuizFrequency]; unknown types and broken entries are ignored. */
fun decodeQuizFrequency(text: String?): Map<QuizType, Int> = text.orEmpty().split(',').mapNotNull { entry ->
    val (name, level) = entry.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
    val type = QuizType.entries.firstOrNull { it.name == name.trim() } ?: return@mapNotNull null
    val value = level.trim().toIntOrNull()?.let(::clampQuizFrequency) ?: return@mapNotNull null
    (type to value).takeIf { value != 0 }
}.toMap()

/** The lengths of a round the user can pick. */
val QUIZ_ROUND_SIZES = listOf(5, 10, 20)

/** The default length of a round. */
const val QUIZ_DEFAULT_ROUND = 10

/** The kinds of question. Each has one or more wordings ([QuizQuestion.variant]). */
enum class QuizType(val category: QuizCategory) {
    /** Which of these records came out first / last. Variants [QuizVariant.EARLIER], [QuizVariant.LATER]. */
    WhichFirst(QuizCategory.Chronology),

    /** Who played on both of these records. */
    CommonMusician(QuizCategory.Musicians),

    /** What a musician plays: on two records ([QuizVariant.BOTH]) or on one ([QuizVariant.SINGLE]). */
    WhatPlays(QuizCategory.Musicians),

    /** Whose record is this cover. */
    CoverArtist(QuizCategory.Records),

    /** Which record has these tracks ([QuizVariant.WHICH]) / which track is not on this record ([QuizVariant.ODD]). */
    TracklistRecord(QuizCategory.Records),

    /** Do you own more records of one year or of another. */
    YearCount(QuizCategory.You),

    /** The year ([QuizVariant.YEAR]) or decade ([QuizVariant.DECADE]) a record came out. */
    WhichYear(QuizCategory.Chronology),

    /** Who plays an instrument on a record. */
    WhoPlays(QuizCategory.Musicians),

    /** On which of these records a person is not in the credits. */
    NotInRecord(QuizCategory.Musicians),

    /** Which of these genres, decades, artists or labels you have most of ([QuizVariant.GENRE], [DECADE][QuizVariant.DECADE], [ARTIST][QuizVariant.ARTIST], [LABEL][QuizVariant.LABEL]). */
    CollectionTop(QuizCategory.You),

    /** How many records of an artist you have. */
    ArtistCount(QuizCategory.You),

    /** Which record is the longest ([QuizVariant.LONGEST]) or has the most tracks ([QuizVariant.TRACKS]). */
    Longest(QuizCategory.Records),

    /** Which label ([QuizVariant.LABEL]) or country ([QuizVariant.COUNTRY]) a record was pressed by or in. */
    Pressing(QuizCategory.Records),

    /** Which country an artist is from (MusicBrainz). */
    ArtistOrigin(QuizCategory.Musicians),

    /** Which of these artists was born or formed first / last. */
    ArtistBorn(QuizCategory.Musicians),

    /** Which record Discogs' community wants ([QuizVariant.WANT]) or has ([QuizVariant.HAVE]) most, or rates highest ([QuizVariant.RATING]). */
    MostWanted(QuizCategory.Records),

    /** Who is not a member of a band. */
    NotMember(QuizCategory.Musicians),

    /** The listening log: which record you played most ([QuizVariant.MOST]), which is not in it ([QuizVariant.NEVER]), which decade ([QuizVariant.DECADE]) or weekday ([QuizVariant.WEEKDAY]) you listen to most. */
    ListenStats(QuizCategory.You),

    /** Purchases and Discogs value: which copy cost most ([QuizVariant.PAID]) or is worth most ([QuizVariant.WORTH]), where ([QuizVariant.SHOP]) and in which year ([QuizVariant.BOUGHT_YEAR]) one was bought. */
    Money(QuizCategory.You),

    /** How many degrees of separation lie between two people of the credits (1 = they are on the same record). */
    Separation(QuizCategory.Musicians),

    /**
     * Put 3–4 records in order of release, oldest first ([QuizVariant.EARLIER]) or newest first ([QuizVariant.LATER]). The only type whose answer is
     * not one of the options: [QuizQuestion.correctIndex] and [QuizAnswer.chosen] are the [QuizOrder.rank] of the order (of the option indexes).
     */
    Ordering(QuizCategory.Chronology),

    /** How old an artist turned in the year a record came out. */
    AgeAtRelease(QuizCategory.Musicians),

    /** Which record came out in the year the user was born. */
    BornYear(QuizCategory.You),

    /** Which record entered the collection ([QuizVariant.LAST_ADDED], [QuizVariant.FIRST_ADDED]) or was bought ([QuizVariant.LAST_BOUGHT], [QuizVariant.FIRST_BOUGHT]) last or first. */
    Arrival(QuizCategory.You),

    /** Who produced a record. */
    WhoProduced(QuizCategory.Musicians),

    /** Who played on a record with one person and on another with the other (the link at two degrees of separation). */
    LinkPerson(QuizCategory.Musicians),

    /** Which of these musicians played on most records of the collection (without being their artist). */
    TopMusician(QuizCategory.Musicians),

    /** A detail of a cover: which record is it. */
    CoverTitle(QuizCategory.Records),

    /** In which of these genres you have most records by Italian ([QuizVariant.ITALIAN]) or foreign ([QuizVariant.FOREIGN]) artists. */
    NationalityGenre(QuizCategory.You),

    /** Which of these genres has the highest share of records by Italian or foreign artists. */
    NationalityShare(QuizCategory.You),

    /** A verse of a song of the collection (from the bundled lyrics): which song ([QuizVariant.SONG]) or which record ([QuizVariant.DISC]) it is from. */
    LyricVerse(QuizCategory.Lyrics),
}

/** The orders of n options as numbers, so that an answer that is an order fits in the one integer every answer is. */
object QuizOrder {
    fun factorial(n: Int): Int {
        var result = 1
        for (i in 2..n) result *= i
        return result
    }

    /** Position of [permutation] (of 0 until n) among all of them in lexicographic order, from 0. */
    fun rank(permutation: List<Int>): Int {
        val n = permutation.size
        return permutation.indices.sumOf { i -> (i + 1 until n).count { permutation[it] < permutation[i] } * factorial(n - 1 - i) }
    }

    /** The permutation of 0 until [n] at [rank]. */
    fun unrank(rank: Int, n: Int): List<Int> {
        val left = (0 until n).toMutableList()
        var rest = rank
        return (0 until n).map { i ->
            val f = factorial(n - 1 - i)
            left.removeAt(rest / f).also { rest %= f }
        }
    }
}

/** The wordings of a [QuizType], stored with the question. */
object QuizVariant {
    const val NONE = ""
    const val EARLIER = "earlier"
    const val LATER = "later"
    const val BOTH = "both"
    const val SINGLE = "single"
    const val WHICH = "which"
    const val ODD = "odd"
    const val YEAR = "year"
    const val DECADE = "decade"
    const val GENRE = "genre"
    const val ARTIST = "artist"
    const val LABEL = "label"
    const val COUNTRY = "country"
    const val LONGEST = "longest"
    const val TRACKS = "tracks"
    const val WANT = "want"
    const val HAVE = "have"
    const val RATING = "rating"
    const val MOST = "most"
    const val NEVER = "never"
    const val WEEKDAY = "weekday"
    const val PAID = "paid"
    const val WORTH = "worth"
    const val SHOP = "shop"
    const val BOUGHT_YEAR = "boughtYear"
    const val RECENT = "recent"
    const val OLDEST = "oldest"
    const val LAST_ADDED = "lastAdded"
    const val FIRST_ADDED = "firstAdded"
    const val LAST_BOUGHT = "lastBought"
    const val FIRST_BOUGHT = "firstBought"
    const val ITALIAN = "italian"
    const val FOREIGN = "foreign"
    const val SONG = "song"
    const val DISC = "disc"
}

/** [QuizItem.reveal] of a record where the person is a main artist (the screen words it). */
object QuizReveal {
    const val MAIN = "*main"
}

/** What tapping an item opens: a record of the collection (by copy key) or an artist page. */
sealed interface QuizRef {
    data class Record(val key: String) : QuizRef
    data class Artist(val id: Long) : QuizRef
}

/** A detail of a cover: [left] and [top] are fractions of its width and height, [size] the fraction of the width shown (a square). */
data class QuizCrop(val left: Float, val top: Float, val size: Float)

/**
 * Something a question shows: a record, a person, a track, a year, an instrument.
 * [reveal] is shown only after the answer (a release date, what a person plays, a count): raw data, the screen words it.
 */
data class QuizItem(
    val text: String,
    /** The artist of a record, the position of a track… always visible. */
    val secondary: String = "",
    val cover: RecordImage? = null,
    val ref: QuizRef? = null,
    val reveal: String = "",
    /** Only this detail of the [cover] is shown until the question is answered. */
    val crop: QuizCrop? = null,
) {
    /** Identity of the item for [QuizQuestion.key]. */
    internal val identity: String
        get() = when (ref) {
            is QuizRef.Record -> "r${ref.key}"
            is QuizRef.Artist -> "a${ref.id}"
            null -> text
        }
}

/**
 * One multiple choice question. The wording is not stored: the screen builds it from [type] and [variant] (Italian strings live in the
 * feature module), so a question read back from the history is worded like a new one.
 * [prompt] is what the question talks about (records, a person, tracks), [options] the choices, [correctIndex] the right one.
 * [difficulty] 0 easy … 2 hard.
 */
data class QuizQuestion(
    val type: QuizType,
    val variant: String,
    val prompt: List<QuizItem>,
    val options: List<QuizItem>,
    val correctIndex: Int,
    val difficulty: Int = 1,
) {
    /** How many answers the question can get: its options, or every order of them for [QuizType.Ordering]. */
    val choices: Int get() = if (type == QuizType.Ordering) QuizOrder.factorial(options.size) else options.size

    init {
        require(correctIndex in 0 until choices) { "correctIndex $correctIndex of $choices" }
    }

    /**
     * What the question is about, whatever the options: its prompt (the person, the record, the tracks), or the records themselves when there is none.
     * A question the user reports as wrong is never asked again about the same subject.
     */
    val reportKey: String
        get() = "${type.name}|$variant|" +
            if (prompt.isNotEmpty()) prompt.joinToString(",") { it.identity } else options.map { it.identity }.sorted().joinToString(",")

    /** Same subjects and options (in any order) = same question: recent ones are not asked again. */
    val key: String
        get() = "${type.name}|$variant|${prompt.joinToString(",") { it.identity }}|${options.map { it.identity }.sorted().joinToString(",")}"
}

/** A question as it was answered. [chosen] = index of the option picked ([QuizOrder.rank] of the order for [QuizType.Ordering]); [sessionStart] groups the answers of one round (epoch millis). */
data class QuizAnswer(
    val id: Long,
    val askedAt: Long,
    val sessionStart: Long,
    val question: QuizQuestion,
    val chosen: Int,
) {
    val isCorrect: Boolean get() = chosen == question.correctIndex
}
