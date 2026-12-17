package com.ilsecondodasinistra.discography.core.model

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Makes the questions. Pure: the same [QuizData] and [Random] give the same question, and a type that cannot be asked with the data
 * at hand (too few records, no credits) simply gives null. The wrong answers are never true: a person is offered as "the musician in
 * common" only when they are not credited on both records, an instrument only when the person plays nothing like it anywhere in the collection.
 */
object QuizGenerator {
    /** How often each type comes up. */
    private val WEIGHTS = mapOf(
        QuizType.WhichFirst to 3,
        QuizType.CommonMusician to 2,
        QuizType.WhatPlays to 2,
        QuizType.CoverArtist to 2,
        QuizType.TracklistRecord to 2,
        QuizType.LyricVerse to 2,
        QuizType.YearCount to 1,
        QuizType.WhichYear to 2,
        QuizType.WhoPlays to 2,
        QuizType.NotInRecord to 1,
        QuizType.CollectionTop to 2,
        QuizType.ArtistCount to 1,
        QuizType.Longest to 2,
        QuizType.Pressing to 2,
        QuizType.ArtistOrigin to 2,
        QuizType.ArtistBorn to 2,
        QuizType.MostWanted to 2,
        QuizType.NotMember to 2,
        QuizType.ListenStats to 2,
        QuizType.Money to 2,
        QuizType.Separation to 1,
        QuizType.Ordering to 3,
        QuizType.AgeAtRelease to 2,
        QuizType.BornYear to 1,
        QuizType.Arrival to 1,
        QuizType.WhoProduced to 2,
        QuizType.LinkPerson to 1,
        QuizType.TopMusician to 1,
        QuizType.CoverTitle to 1,
        QuizType.NationalityGenre to 1,
        QuizType.NationalityShare to 1,
    )

    /** Each step of the frequency multiplies the weight of a type by this. */
    private const val STEP = 1.5

    private const val TRIES = 80
    private const val OPTIONS = 4

    /** No type more than this many times in a row. */
    private const val MAX_IN_A_ROW = 2

    /** Tries to get a question that was not reported. */
    private const val BLOCKED_TRIES = 12

    /** A genre, decade, artist or label with fewer records than this is not asked about. */
    private const val MIN_GROUP = 3

    /** A genre needs this many records to have a share of Italian or foreign ones worth asking about. */
    private const val MIN_SHARE_GROUP = 8

    /** A Discogs rating is asked about only when this many people gave one. */
    private const val MIN_RATINGS = 20

    /** The most degrees offered as an option (chains in a collection are short). */
    private const val MAX_DEGREES = 6

    /** The listening log is asked about only with this much listening in it. */
    private const val MIN_LISTENS = 20f

    /** Width of the detail of a cover for an easy, medium and hard question. */
    private val CROP_SIZES = floatArrayOf(0.55f, 0.42f, 0.33f)

    /**
     * A new question of one of [types], or null when none can be made. [avoid] holds the [QuizQuestion.key]s asked recently:
     * the types are tried in a random order weighted by [WEIGHTS], so a type that can't be asked gives way to the next.
     */
    fun next(
        data: QuizData,
        types: Set<QuizType>,
        random: Random,
        avoid: Set<String> = emptySet(),
        /** Only questions of this difficulty (0 easy … 2 hard); null = any. A type that has none of it gives way to the next. */
        level: Int? = null,
        /** The types of the questions just asked, the latest last: no type comes up a third time in a row. */
        recent: List<QuizType> = emptyList(),
        /** [QuizQuestion.reportKey]s the user reported as wrong: never asked again. */
        blocked: Set<String> = emptySet(),
        /** What the user chose for each type ([QUIZ_NEVER] = not asked, otherwise ×1.5 per step around the usual weight). */
        frequency: Map<QuizType, Int> = emptyMap(),
        /** Which artists the lyric questions may be about (Italian, foreign); both = all. */
        lyricsOrigins: Set<LyricsOrigin> = LyricsOrigin.entries.toSet(),
    ): QuizQuestion? {
        val tired = recent.takeLast(MAX_IN_A_ROW).takeIf { it.size == MAX_IN_A_ROW && it.distinct().size == 1 }?.first()
        // Without the type just repeated, unless it is all there is.
        val allowed = types.filterTo(HashSet()) { frequency[it] != QUIZ_NEVER }
        val usable = (allowed - listOfNotNull(tired).toSet()).ifEmpty { allowed }
        val order = weightedOrder(usable, frequency, random)
        return order.firstNotNullOfOrNull { type ->
            // A reported question comes back with other options (the same subject): try again a few times.
            repeat(BLOCKED_TRIES) {
                val question = generate(type, data, random, avoid, level, lyricsOrigins) ?: return@firstNotNullOfOrNull null
                if (question.reportKey !in blocked) return@firstNotNullOfOrNull question
            }
            null
        }
    }

    /** The weight of [type]: its usual one times 1.5 for each step of [frequency] (0 for [QUIZ_NEVER]). */
    internal fun weight(type: QuizType, frequency: Map<QuizType, Int>): Double {
        val level = frequency[type] ?: 0
        return if (level <= QUIZ_NEVER) 0.0 else WEIGHTS.getValue(type) * Math.pow(STEP, level.toDouble())
    }

    /** [types] in a random order where the heavier ones tend to come first (each draw is proportional to the weight, without repeats). */
    internal fun weightedOrder(types: Collection<QuizType>, frequency: Map<QuizType, Int>, random: Random): List<QuizType> =
        types.filter { weight(it, frequency) > 0 }
            .map { it to -kotlin.math.ln(1.0 - random.nextDouble()) / weight(it, frequency) }
            .sortedBy { it.second }
            .map { it.first }

    fun generate(type: QuizType, data: QuizData, random: Random, avoid: Set<String> = emptySet(), level: Int? = null, lyricsOrigins: Set<LyricsOrigin> = LyricsOrigin.entries.toSet()): QuizQuestion? = when (type) {
        QuizType.WhichFirst -> whichFirst(data, random, avoid, level)
        QuizType.CommonMusician -> commonMusician(data, random, avoid, level)
        QuizType.WhatPlays -> eitherFirst(random, { whatPlaysBoth(data, random, avoid, level) }, { whatPlaysSingle(data, random, avoid, level) })
        QuizType.CoverArtist -> coverArtist(data, random, avoid, level)
        QuizType.TracklistRecord -> eitherFirst(random, { tracksWhich(data, random, avoid, level) }, { tracksOdd(data, random, avoid, level) })
        QuizType.LyricVerse -> eitherFirst(random, { lyricVerse(data, random, avoid, level, QuizVariant.SONG, lyricsOrigins) }, { lyricVerse(data, random, avoid, level, QuizVariant.DISC, lyricsOrigins) })
        QuizType.YearCount -> yearCount(data, random, avoid, level)
        QuizType.WhichYear -> eitherFirst(random, { whichYear(data, random, avoid, level, QuizVariant.YEAR) }, { whichYear(data, random, avoid, level, QuizVariant.DECADE) })
        QuizType.WhoPlays -> whoPlays(data, random, avoid, level)
        QuizType.NotInRecord -> notInRecord(data, random, avoid, level)
        QuizType.CollectionTop -> listOf(QuizVariant.GENRE, QuizVariant.DECADE, QuizVariant.ARTIST, QuizVariant.LABEL).shuffled(random)
            .firstNotNullOfOrNull { collectionTop(data, random, avoid, level, it) }
        QuizType.ArtistCount -> artistCount(data, random, avoid, level)
        QuizType.Longest -> eitherFirst(random, { longest(data, random, avoid, level, QuizVariant.LONGEST) }, { longest(data, random, avoid, level, QuizVariant.TRACKS) })
        QuizType.Pressing -> eitherFirst(random, { pressingLabel(data, random, avoid, level) }, { pressingCountry(data, random, avoid, level) })
        QuizType.ArtistOrigin -> artistOrigin(data, random, avoid, level)
        QuizType.ArtistBorn -> artistBorn(data, random, avoid, level)
        QuizType.MostWanted -> listOf(QuizVariant.WANT, QuizVariant.HAVE, QuizVariant.RATING).shuffled(random).firstNotNullOfOrNull { mostWanted(data, random, avoid, level, it) }
        QuizType.NotMember -> notMember(data, random, avoid, level)
        QuizType.ListenStats -> listOf(QuizVariant.MOST, QuizVariant.NEVER, QuizVariant.DECADE, QuizVariant.WEEKDAY, QuizVariant.RECENT, QuizVariant.OLDEST).shuffled(random)
            .firstNotNullOfOrNull { listenStats(data, random, avoid, level, it) }
        QuizType.Separation -> separation(data, random, avoid, level)
        QuizType.Ordering -> ordering(data, random, avoid, level)
        QuizType.AgeAtRelease -> ageAtRelease(data, random, avoid, level)
        QuizType.BornYear -> bornYear(data, random, avoid, level)
        QuizType.Arrival -> listOf(QuizVariant.LAST_ADDED, QuizVariant.FIRST_ADDED, QuizVariant.LAST_BOUGHT, QuizVariant.FIRST_BOUGHT).shuffled(random)
            .firstNotNullOfOrNull { arrival(data, random, avoid, level, it) }
        QuizType.WhoProduced -> whoProduced(data, random, avoid, level)
        QuizType.LinkPerson -> linkPerson(data, random, avoid, level)
        QuizType.TopMusician -> topMusician(data, random, avoid, level)
        QuizType.CoverTitle -> coverTitle(data, random, avoid, level)
        QuizType.NationalityGenre -> listOf(Nationality.Italian, Nationality.Foreign).shuffled(random).firstNotNullOfOrNull { nationalityGenre(data, random, avoid, level, it) }
        QuizType.NationalityShare -> listOf(Nationality.Italian, Nationality.Foreign).shuffled(random).firstNotNullOfOrNull { nationalityShare(data, random, avoid, level, it) }
        QuizType.Money -> listOf(QuizVariant.PAID, QuizVariant.WORTH, QuizVariant.SHOP, QuizVariant.BOUGHT_YEAR).shuffled(random)
            .firstNotNullOfOrNull { money(data, random, avoid, level, it) }
    }

    // --- Chronology ---

    /** The earliest (or latest) of 2–4 records; the harder, the more records and the closer the dates. Dates must tell them apart. */
    private fun whichFirst(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val pool = data.dated
        val earlier = random.nextBoolean()
        val levels = if (level != null) listOf(level) else (0..2).toList().let { listOf(random.nextInt(3)) + it }.distinct()
        levels.forEach { difficulty ->
            val count = 2 + difficulty
            val (minGap, maxGap) = when (difficulty) { 0 -> 8 to 99; 1 -> 3 to 12; else -> 0 to 6 }
            repeat(TRIES) {
                val picks = pool.pick(random, count)
                if (picks.isEmpty() || picks.map { it.first.title.lowercase() }.distinct().size < count) return@repeat
                val extreme = picks.indices.firstOrNull { i ->
                    picks.indices.all { j -> j == i || compareDates(picks[i].second, picks[j].second)?.let { if (earlier) it < 0 else it > 0 } == true }
                } ?: return@repeat
                val gap = picks.indices.filter { it != extreme }.minOf { abs(picks[extreme].second.year - picks[it].second.year) }
                if (gap < minGap || gap > maxGap) return@repeat
                val options = picks.map { (record, date) -> record.item(reveal = date.toString()) }
                val question = QuizQuestion(QuizType.WhichFirst, if (earlier) QuizVariant.EARLIER else QuizVariant.LATER, emptyList(), options, extreme, difficulty)
                if (question.key !in avoid) return question
            }
        }
        return null
    }

    /** Which of two dates comes first, null when they are not told apart (same year, one without a month…). */
    internal fun compareDates(a: PartialDate, b: PartialDate): Int? {
        if (a.year != b.year) return a.year.compareTo(b.year)
        val ma = a.month ?: return null
        val mb = b.month ?: return null
        if (ma != mb) return ma.compareTo(mb)
        val da = a.day ?: return null
        val db = b.day ?: return null
        return da.compareTo(db).takeIf { it != 0 }
    }

    // --- Musicians ---

    /** A musician who played on two records without being their artist, among people who did not. */
    private fun commonMusician(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val candidates = data.playerReleases.filterValues { it.size >= 2 }.keys.toList()
        if (candidates.isEmpty()) return null
        val musicians = candidates
        repeat(TRIES) {
            val person = candidates.random(random)
            val (a, b) = data.playerReleases.getValue(person).shuffled(random).take(2).let { if (it.size < 2) return@repeat else it }
            val recordA = data.byRelease[a] ?: return@repeat
            val recordB = data.byRelease[b] ?: return@repeat
            val difficulty = random.level(level)
            fun inBoth(id: Long) = data.releasesOf[id].orEmpty().let { a in it && b in it }
            val near = (data.playersOf[a].orEmpty() + data.playersOf[b].orEmpty()).filter { it != person && !inBoth(it) }.shuffled(random)
            val far = musicians.filter { it != person && data.releasesOf[it].orEmpty().none { r -> r == a || r == b } }.shuffled(random)
            val wrong = (near.take(difficulty) + far).distinctBy { data.names[it] }.filter { data.names[it] != data.names[person] }.take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val options = (wrong + person).shuffled(random)
            val question = QuizQuestion(
                QuizType.CommonMusician, QuizVariant.NONE,
                listOf(recordA.item(reveal = data.played(person, a)), recordB.item(reveal = data.played(person, b))),
                options.map { data.personItem(it) }, options.indexOf(person), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** What a musician plays on two records: an instrument credited to them on both. */
    private fun whatPlaysBoth(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        if (level != null && level != 1) return null
        val candidates = data.instrumentReleases.filterValues { it.size >= 2 }.keys.toList()
        if (candidates.isEmpty()) return null
        repeat(TRIES) {
            val person = candidates.random(random)
            val releases = data.instrumentReleases.getValue(person).shuffled(random)
            var found: Triple<Long, Long, List<String>>? = null
            search@ for (i in releases.indices) for (j in i + 1 until releases.size) {
                val common = (data.instruments.getValue(person).getValue(releases[i]).keys intersect data.instruments.getValue(person).getValue(releases[j]).keys)
                    .filterNot { QuizInstruments.isVoice(it) }
                if (common.isNotEmpty()) { found = Triple(releases[i], releases[j], common.toList()); break@search }
            }
            val (a, b, common) = found ?: return@repeat
            val recordA = data.byRelease[a] ?: return@repeat
            val recordB = data.byRelease[b] ?: return@repeat
            val correct = data.instruments.getValue(person).getValue(a).getValue(common.random(random))
            val wrong = data.wrongInstruments(person, correct, random) ?: return@repeat
            val options = (wrong + correct).shuffled(random)
            val question = QuizQuestion(
                QuizType.WhatPlays, QuizVariant.BOTH,
                listOf(data.personItem(person), recordA.item(reveal = data.played(person, a)), recordB.item(reveal = data.played(person, b))),
                options.map { QuizItem(it) }, options.indexOf(correct), 1,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** What a musician plays on one record. */
    private fun whatPlaysSingle(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        if (level != null && level != 0) return null
        val candidates = data.instrumentReleases.filterValues { it.size >= 2 }.keys.toList()
        if (candidates.isEmpty()) return null
        repeat(TRIES) {
            val person = candidates.random(random)
            val release = data.instrumentReleases.getValue(person).random(random)
            val record = data.byRelease[release] ?: return@repeat
            val played = data.instruments.getValue(person).getValue(release).values.toList()
            val correct = played.filterNot { QuizInstruments.isVoice(it) }.randomOrNull(random) ?: return@repeat
            val wrong = data.wrongInstruments(person, correct, random) ?: return@repeat
            val options = (wrong + correct).shuffled(random)
            val question = QuizQuestion(
                QuizType.WhatPlays, QuizVariant.SINGLE,
                listOf(data.personItem(person), record.item(reveal = played.joinToString(", "))),
                options.map { QuizItem(it) }, options.indexOf(correct), 0,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    // --- Records ---

    /** Whose record is this cover; the harder, the more the other artists share its genre. */
    private fun coverArtist(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val pool = data.releases.filter { it.cover != null && it.artist.isNotBlank() && !it.artist.startsWith("Various") }
        if (pool.size < OPTIONS) return null
        repeat(TRIES) {
            val target = pool.random(random)
            val difficulty = random.level(level)
            fun other(r: RecordSummary) = r.artist != target.artist && !target.artist.contains(r.artist) && !r.artist.contains(target.artist)
            val similar = if (difficulty == 0) emptyList() else pool.filter { other(it) && it.genres.any { g -> g in target.genres } }.shuffled(random)
            val wrong = (similar + pool.filter(::other).shuffled(random)).distinctBy { it.artist }.take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val options = (wrong + target).shuffled(random)
            // A detail, not the whole cover (the artist's name is often printed on it); the harder, the smaller, and away from the edges.
            val size = CROP_SIZES[difficulty]
            val crop = QuizCrop(random.nextFloat() * (0.76f - size) + 0.12f, random.nextFloat() * (0.76f - size) + 0.12f, size)
            val question = QuizQuestion(
                QuizType.CoverArtist, QuizVariant.NONE,
                listOf(target.item(reveal = (target.originalYear ?: target.year)?.toString().orEmpty()).copy(crop = crop)),
                options.map { data.artistItem(it) }, options.indexOf(target), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Three tracks only one record of the collection has: which record. */
    private fun tracksWhich(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val candidates = data.releases.filter { data.uniqueTracks(it).size >= 3 }
        if (candidates.size < OPTIONS) return null
        repeat(TRIES) {
            val target = candidates.random(random)
            val tracks = data.uniqueTracks(target).shuffled(random).take(3)
            val difficulty = random.level(level)
            val similar = if (difficulty == 0) emptyList() else data.releases.filter { it.releaseId != target.releaseId && it.genres.any { g -> g in target.genres } }.shuffled(random)
            val wrong = (similar + data.releases.filter { it.releaseId != target.releaseId }.shuffled(random)).distinctBy { it.title.lowercase() }
                .filter { it.title.lowercase() != target.title.lowercase() }.take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val options = (wrong + target).shuffled(random)
            val question = QuizQuestion(
                QuizType.TracklistRecord, QuizVariant.WHICH,
                tracks.map { QuizItem(it) }, options.map { it.item() }, options.indexOf(target), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Three tracks of a record and one of another: which does not belong. */
    private fun tracksOdd(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val candidates = data.releases.filter { r -> r.trackTitles.distinctBy(QuizData::normalizeTrack).count { QuizData.normalizeTrack(it).length >= QuizData.MIN_TRACK_TITLE } >= 3 }
        if (candidates.size < 2) return null
        repeat(TRIES) {
            val target = candidates.random(random)
            val difficulty = random.level(level)
            val own = target.trackTitles.distinctBy(QuizData::normalizeTrack).filter { QuizData.normalizeTrack(it).length >= QuizData.MIN_TRACK_TITLE }.shuffled(random).take(3)
            val ownNormalized = own.map(QuizData::normalizeTrack).toSet()
            val sources = data.releases.filter { it.releaseId != target.releaseId }.let { all ->
                if (difficulty == 0) all.shuffled(random) else all.filter { it.genres.any { g -> g in target.genres } }.shuffled(random) + all.shuffled(random)
            }
            val source = sources.firstOrNull { s -> data.uniqueTracks(s).any { QuizData.normalizeTrack(it) !in ownNormalized } } ?: return@repeat
            val foreign = data.uniqueTracks(source).first { QuizData.normalizeTrack(it) !in ownNormalized }
            // Another release's song counts only if none of the record's tracks has that title (the title may be on both under another spelling).
            if (target.trackTitles.any { QuizData.normalizeTrack(it) == QuizData.normalizeTrack(foreign) }) return@repeat
            val options = (own.map { QuizItem(it) } + QuizItem(foreign, reveal = "${source.title} — ${source.artist}", ref = QuizRef.Record(source.key))).shuffled(random)
            val question = QuizQuestion(
                QuizType.TracklistRecord, QuizVariant.ODD,
                listOf(target.item()), options, options.indexOfFirst { it.text == foreign }, difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /**
     * Two consecutive lines of a song's lyrics: which song ([QuizVariant.SONG]) or which record ([QuizVariant.DISC]). **Never true**: both lines of the verse
     * must be found in this one track of the whole collection (a chorus repeated by a live version or a cover is not asked), so no other track with lyrics
     * can hold it; wrong songs also never share the title of the right one, and wrong records never have a track of that title.
     */
    private fun lyricVerse(data: QuizData, random: Random, avoid: Set<String>, level: Int?, variant: String, origins: Set<LyricsOrigin>): QuizQuestion? {
        // Only songs of the origins asked (the right one and the wrong ones): a song's uniqueness is still judged on the whole collection ([QuizData.verseOf]).
        val tracks = data.lyricTracks.filter { data.isLyricsOriginAsked(it.releaseId, origins) }
        if (tracks.size < OPTIONS) return null
        repeat(TRIES) {
            val target = tracks.random(random)
            val release = data.byRelease[target.releaseId] ?: return@repeat
            val verse = data.verseOf(target, random) ?: return@repeat
            val title = QuizData.normalizeTrack(target.title)
            val difficulty = random.level(level)
            val prompt = QuizItem(verse.joinToString("\n"), reveal = "${target.title} · ${release.title}")
            val question = if (variant == QuizVariant.SONG) {
                val verseLines = verse.map(::normalizeLyric)
                val others = tracks.filter { QuizData.normalizeTrack(it.title) != title && data.lineOwnersOf(it).none { line -> line in verseLines } }
                val pool = if (difficulty == 0) others.shuffled(random)
                else others.filter { data.byRelease[it.releaseId]?.artist == release.artist }.shuffled(random) + others.shuffled(random)
                // One song per record (an option is tapped through its record), none from the record of the right one.
                val wrong = pool.filter { it.releaseId != target.releaseId }.distinctBy { it.releaseId }.distinctBy { QuizData.normalizeTrack(it.title) }.take(OPTIONS - 1)
                if (wrong.size < OPTIONS - 1) return@repeat
                val options = (wrong + target).shuffled(random).map { t ->
                    val r = data.byRelease.getValue(t.releaseId)
                    QuizItem(t.title, secondary = r.artist, ref = QuizRef.Record(r.key), reveal = r.title)
                }
                QuizQuestion(QuizType.LyricVerse, variant, listOf(prompt), options, options.indexOfFirst { it.text == target.title && it.ref == QuizRef.Record(release.key) }, difficulty)
            } else {
                val others = data.releases.filter { data.isLyricsOriginAsked(it.releaseId, origins) && it.releaseId != target.releaseId && it.trackTitles.none { t -> QuizData.normalizeTrack(t) == title } }
                val pool = if (difficulty == 0) others.shuffled(random)
                else others.filter { it.artist == release.artist || it.genres.any { g -> g in release.genres } }.shuffled(random) + others.shuffled(random)
                val wrong = pool.distinctBy { it.title.lowercase() }.filter { it.title.lowercase() != release.title.lowercase() }.take(OPTIONS - 1)
                if (wrong.size < OPTIONS - 1) return@repeat
                val options = (wrong + release).shuffled(random)
                QuizQuestion(QuizType.LyricVerse, variant, listOf(prompt), options.map { it.item() }, options.indexOf(release), difficulty)
            }
            if (question.key !in avoid) return question
        }
        return null
    }

    // --- You ---

    /** Do you have more records of one year or of another (original release year, copies counted). */
    private fun yearCount(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val counts = data.copies.mapNotNull { it.originalYear ?: it.year }.groupingBy { it }.eachCount().filterValues { it >= 2 }
        val years = counts.keys.toList()
        if (years.size < 2) return null
        repeat(TRIES) {
            val (a, b) = years.shuffled(random).take(2)
            val low = minOf(counts.getValue(a), counts.getValue(b))
            val high = maxOf(counts.getValue(a), counts.getValue(b))
            if (low == high) return@repeat
            val difficulty = when { high >= low * 3 -> 0; high >= low * 3 / 2 -> 1; else -> 2 }
            if (level != null && difficulty != level) return@repeat
            val options = listOf(a, b).map { QuizItem(it.toString(), reveal = counts.getValue(it).toString()) }
            val question = QuizQuestion(QuizType.YearCount, QuizVariant.NONE, emptyList(), options, if (counts.getValue(a) > counts.getValue(b)) 0 else 1, difficulty)
            if (question.key !in avoid) return question
        }
        return null
    }


    /**
     * 3–4 records to put in order of release: the harder, the more records and the closer the dates. Every pair must be told apart by its dates.
     * The options are in the order shown (random), the answer is the order of their indexes ([QuizOrder.rank]).
     */
    private fun ordering(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val pool = data.dated
        if (pool.size < 4) return null
        val earlier = random.nextBoolean()
        repeat(TRIES) {
            val difficulty = random.level(level)
            val count = if (difficulty == 0) 3 else 4
            val minGap = listOf(6, 4, 0)[difficulty]
            val picks = pool.pick(random, count)
            if (picks.isEmpty() || picks.map { it.first.title.lowercase() }.distinct().size < count) return@repeat
            // Oldest first; a pair the dates don't tell apart spoils the question.
            val allKnown = picks.indices.all { i -> picks.indices.all { j -> i == j || compareDates(picks[i].second, picks[j].second) != null } }
            if (!allKnown) return@repeat
            val oldestFirst = picks.indices.sortedWith { a, b -> compareDates(picks[a].second, picks[b].second) ?: 0 }
            if (oldestFirst.zipWithNext().any { (a, b) -> picks[b].second.year - picks[a].second.year < minGap }) return@repeat
            val answer = if (earlier) oldestFirst else oldestFirst.reversed()
            // Shown already in the right order = nothing to do.
            if (answer == picks.indices.toList()) return@repeat
            val question = QuizQuestion(
                QuizType.Ordering, if (earlier) QuizVariant.EARLIER else QuizVariant.LATER, emptyList(),
                picks.map { (record, date) -> record.item(reveal = date.toString()) }, QuizOrder.rank(answer), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    // --- More chronology ---

    /** The year (or decade) of a record; the harder, the closer the wrong ones. Options in order, as years are read. */
    private fun whichYear(data: QuizData, random: Random, avoid: Set<String>, level: Int?, variant: String): QuizQuestion? {
        val pool = data.dated
        if (pool.size < OPTIONS) return null
        val decades = variant == QuizVariant.DECADE
        val step = if (decades) 10 else 1
        val low = pool.minOf { it.second.year }.let { if (decades) it / 10 * 10 else it - 2 }
        val high = pool.maxOf { it.second.year }.let { if (decades) it / 10 * 10 else it }
        repeat(TRIES) {
            val (record, date) = pool.random(random)
            val difficulty = random.level(level)
            val correct = if (decades) date.year / 10 * 10 else date.year
            // Distance of the wrong ones from the right one, in steps (years or decades).
            val range = if (decades) listOf(2..5, 1..3, 1..2)[difficulty] else listOf(6..20, 3..8, 1..3)[difficulty]
            val wrong = range.flatMap { listOf(correct - it * step, correct + it * step) }.filter { it in low..high }.shuffled(random).take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val years = (wrong + correct).sorted()
            val question = QuizQuestion(
                QuizType.WhichYear, variant, listOf(record.item(reveal = date.toString())),
                years.map { QuizItem(it.toString()) }, years.indexOf(correct), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    // --- More musicians ---

    /** Who plays an instrument on a record; the harder, the more of the wrong ones are on that same record with something else. */
    private fun whoPlays(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val candidates = data.instrumentReleases.keys.toList()
        if (candidates.size < OPTIONS) return null
        repeat(TRIES) {
            val person = candidates.random(random)
            val release = data.instrumentReleases.getValue(person).random(random)
            val record = data.byRelease[release] ?: return@repeat
            val instrument = data.instruments.getValue(person).getValue(release).values.random(random)
            val words = QuizInstruments.tokens(instrument)
            if (words.isEmpty()) return@repeat
            val difficulty = random.level(level)
            // Nobody offered plays anything that shares a word with the instrument, anywhere in the collection.
            fun cannot(id: Long) = id != person && data.personInstruments[id].orEmpty().none { QuizInstruments.tokens(it).any { word -> word in words } }
            val near = data.playersOf[release].orEmpty().filter(::cannot).shuffled(random)
            val far = candidates.filter { cannot(it) && release !in data.releasesOf[it].orEmpty() }.shuffled(random)
            val wrong = (near.take(difficulty) + far).distinctBy { data.names[it] }.filter { data.names[it] != data.names[person] }.take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val options = (wrong + person).shuffled(random)
            val question = QuizQuestion(
                QuizType.WhoPlays, QuizVariant.NONE, listOf(record.item(), QuizItem(instrument)),
                options.map { data.personItem(it).copy(reveal = data.played(it, release)) }, options.indexOf(person), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Three records where a person is in the credits (or is the artist) and one where they are not. The "not" is about the data: the credits say so. */
    private fun notInRecord(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val people = data.releasesOf.filterValues { it.size >= 3 }.keys.toList()
        if (people.isEmpty()) return null
        repeat(TRIES) {
            val person = people.random(random)
            val name = data.names.getValue(person)
            val inCredits = data.releasesOf.getValue(person)
            val shown = inCredits.shuffled(random).take(3).mapNotNull { data.byRelease[it] }
            if (shown.size < 3) return@repeat
            val difficulty = random.level(level)
            // Absent by id and by name (a credit without a Discogs id has no id to compare).
            val absent = data.releases.filter { it.releaseId !in inCredits && !it.mentions(name) }
            val similar = if (difficulty == 0) emptyList() else absent.filter { r -> r.genres.any { g -> shown.any { g in it.genres } } }
            val missing = (similar.ifEmpty { absent }).randomOrNull(random) ?: return@repeat
            val options = (shown + missing).shuffled(random)
            if (options.map { it.title.lowercase() }.distinct().size < OPTIONS) return@repeat
            val question = QuizQuestion(
                QuizType.NotInRecord, QuizVariant.NONE, listOf(data.personItem(person)),
                options.map { r -> r.item(reveal = if (r === missing) "" else data.roleLine(person, r.releaseId)) }, options.indexOf(missing), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    // --- More about you ---

    /** Which of four genres, decades, artists or labels you have most of; the closer the top two, the harder. Counts are copies. */
    private fun collectionTop(data: QuizData, random: Random, avoid: Set<String>, level: Int?, variant: String): QuizQuestion? {
        val counts: Map<String, Int> = when (variant) {
            QuizVariant.GENRE -> data.copies.flatMap { it.genres.distinct() }
            QuizVariant.DECADE -> data.copies.mapNotNull { it.decade?.toString() }
            QuizVariant.ARTIST -> data.copies.map { it.artist }.filter { it.isNotBlank() && !it.startsWith("Various") }
            else -> data.copies.map { it.label }.filter { it.isNotBlank() }
        }.groupingBy { it }.eachCount().filterValues { it >= MIN_GROUP }
        if (counts.size < OPTIONS) return null
        repeat(TRIES) {
            val picks = counts.keys.toList().pick(random, OPTIONS)
            val values = picks.map { counts.getValue(it) }
            val top = values.max()
            if (values.count { it == top } != 1) return@repeat
            val second = values.sortedDescending()[1]
            val difficulty = when { top >= second * 2 -> 0; top * 10 >= second * 14 -> 1; else -> 2 }
            if (level != null && difficulty != level) return@repeat
            val question = QuizQuestion(
                QuizType.CollectionTop, variant, emptyList(),
                picks.map { QuizItem(it, reveal = counts.getValue(it).toString()) }, values.indexOf(top), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** What the copies of a genre say about [wanted]: how many are, how many surely are, how many could be (once unknown countries are known). */
    private class NationalityFigures(val total: Int, val current: Int, val sure: Int, val possible: Int)

    private fun nationalityFigures(data: QuizData, wanted: Nationality): Map<String, NationalityFigures> {
        val rows = HashMap<String, IntArray>()
        data.copies.forEach { copy ->
            val countries = data.countriesOf(copy)
            val flags = intArrayOf(
                1,
                if (recordNationality(countries) == wanted) 1 else 0,
                if (isNationalitySure(countries, wanted)) 1 else 0,
                if (isNationalityPossible(countries, wanted)) 1 else 0,
            )
            copy.genres.distinct().forEach { genre -> rows.getOrPut(genre) { IntArray(4) }.also { row -> flags.forEachIndexed { i, n -> row[i] += n } } }
        }
        return rows.mapValues { (_, r) -> NationalityFigures(r[0], r[1], r[2], r[3]) }
    }

    /**
     * In which of four genres you have most records by Italian (or foreign) artists, by the majority of each record's main artists. The answer
     * must hold whatever MusicBrainz says about the artists it doesn't know: the right genre has more records that surely are than any
     * other could possibly have. The numbers shown after the answer are the current ones.
     */
    private fun nationalityGenre(data: QuizData, random: Random, avoid: Set<String>, level: Int?, wanted: Nationality): QuizQuestion? {
        val figures = nationalityFigures(data, wanted).filterValues { it.total >= MIN_GROUP }
        if (figures.size < OPTIONS) return null
        repeat(TRIES) {
            val picks = figures.keys.toList().pick(random, OPTIONS)
            val top = picks.maxBy { figures.getValue(it).current }
            val others = picks.filter { it != top }
            if (others.any { figures.getValue(top).sure <= figures.getValue(it).possible }) return@repeat
            val best = figures.getValue(top).current
            val second = others.maxOf { figures.getValue(it).current }
            val difficulty = when { best >= second * 2 -> 0; best * 10 >= second * 14 -> 1; else -> 2 }
            if (level != null && difficulty != level) return@repeat
            val question = QuizQuestion(
                QuizType.NationalityGenre, if (wanted == Nationality.Italian) QuizVariant.ITALIAN else QuizVariant.FOREIGN, emptyList(),
                picks.map { QuizItem(it, reveal = figures.getValue(it).current.toString()) }, picks.indexOf(top), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /**
     * Which of four genres (with enough records to have a share) has the highest share of records by Italian (or foreign) artists. Safe like
     * [nationalityGenre]: the lowest share the right genre can have beats the highest any other can. The shares shown are the current ones, in percent.
     */
    private fun nationalityShare(data: QuizData, random: Random, avoid: Set<String>, level: Int?, wanted: Nationality): QuizQuestion? {
        val figures = nationalityFigures(data, wanted).filterValues { it.total >= MIN_SHARE_GROUP }
        if (figures.size < OPTIONS) return null
        fun percent(f: NationalityFigures) = (f.current * 100.0 / f.total).roundToInt()
        repeat(TRIES) {
            val picks = figures.keys.toList().pick(random, OPTIONS)
            val top = picks.maxBy { figures.getValue(it).current.toDouble() / figures.getValue(it).total }
            val t = figures.getValue(top)
            // sure / total of the right one against possible / total of each other, cross-multiplied.
            if (picks.any { it != top && figures.getValue(it).let { o -> t.sure.toLong() * o.total <= o.possible.toLong() * t.total } }) return@repeat
            val gap = percent(t) - picks.filter { it != top }.maxOf { percent(figures.getValue(it)) }
            val difficulty = when { gap >= 20 -> 0; gap >= 8 -> 1; else -> 2 }
            if (level != null && difficulty != level) return@repeat
            val question = QuizQuestion(
                QuizType.NationalityShare, if (wanted == Nationality.Italian) QuizVariant.ITALIAN else QuizVariant.FOREIGN, emptyList(),
                picks.map { QuizItem(it, reveal = percent(figures.getValue(it)).toString()) }, picks.indexOf(top), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** How many records of an artist you have (as main artist, like the artist page); the harder, the closer the other numbers. */
    private fun artistCount(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val counts = data.mainReleases.mapValues { (_, releases) -> data.copies.count { it.releaseId in releases } }.filterValues { it in MIN_GROUP..60 }
        if (counts.isEmpty()) return null
        repeat(TRIES) {
            val artist = counts.keys.random(random)
            val n = counts.getValue(artist)
            val difficulty = random.level(level)
            val reach = listOf(9, 4, 2)[difficulty]
            val wrong = (1..reach).flatMap { listOf(n - it, n + it) }.filter { it >= 1 }.shuffled(random).take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val numbers = (wrong + n).sorted()
            val question = QuizQuestion(
                QuizType.ArtistCount, QuizVariant.NONE, listOf(QuizItem(data.names.getValue(artist), ref = QuizRef.Artist(artist))),
                numbers.map { QuizItem(it.toString()) }, numbers.indexOf(n), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }


    // --- Records, from the facts ---

    /** The longest record (known track times only) or the one with most tracks among 2–4; the harder, the closer. */
    private fun longest(data: QuizData, random: Random, avoid: Set<String>, level: Int?, variant: String): QuizQuestion? {
        val byTracks = variant == QuizVariant.TRACKS
        val pool = data.factsByRelease.values.filter { if (byTracks) it.trackCount > 0 else it.durationMs > 0 && !it.durationEstimated }
        if (pool.size < OPTIONS) return null
        fun metric(f: RecordFacts) = if (byTracks) f.trackCount.toLong() else f.durationMs
        repeat(TRIES) {
            val difficulty = random.level(level)
            val count = 2 + difficulty
            val picks = pool.pick(random, count)
            if (picks.isEmpty() || picks.map { it.record.title.lowercase() }.distinct().size < count) return@repeat
            val sorted = picks.map(::metric).sortedDescending()
            val ratio = listOf(1.5, 1.2, 1.05)[difficulty]
            if (sorted[0] == sorted[1] || sorted[0] < sorted[1] * ratio) return@repeat
            val top = picks.indexOfFirst { metric(it) == sorted[0] }
            val question = QuizQuestion(
                QuizType.Longest, variant, emptyList(), picks.map { it.record.item(reveal = metric(it).toString()) }, top, difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** The label of a record; the wrong ones are labels of the collection that are not on that record (the harder, the more they share its genre). */
    private fun pressingLabel(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val labels = data.factsByRelease.values.flatMap { it.labels.distinct() }.groupingBy { it }.eachCount().filterValues { it >= 2 }.keys
        val targets = data.factsByRelease.values.filter { f -> f.labels.any { it in labels } }
        if (labels.size < OPTIONS || targets.isEmpty()) return null
        repeat(TRIES) {
            val target = targets.random(random)
            val correct = target.labels.filter { it in labels }.random(random)
            val own = target.labels.map { it.lowercase() }.toSet()
            val difficulty = random.level(level)
            val sameGenre = if (difficulty == 0) emptyList() else data.factsByRelease.values
                .filter { f -> f.record.genres.any { it in target.record.genres } }.flatMap { it.labels }.filter { it in labels }.distinct().shuffled(random)
            val wrong = (sameGenre + labels.shuffled(random)).distinct().filter { it.lowercase() !in own }.take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val options = (wrong + correct).shuffled(random)
            val question = QuizQuestion(
                QuizType.Pressing, QuizVariant.LABEL, listOf(target.record.item(reveal = target.labels.joinToString(", "))),
                options.map { QuizItem(it) }, options.indexOf(correct), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** The country of the pressing owned, among the most common ones of the collection (Discogs words them: "Italy", "Europe", "UK"). */
    private fun pressingCountry(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        if (level != null && level != 1) return null
        val counts = data.factsByRelease.values.mapNotNull { it.country }.groupingBy { it }.eachCount().filterValues { it >= MIN_GROUP }
        val common = counts.entries.sortedByDescending { it.value }.take(8).map { it.key }
        if (common.size < OPTIONS) return null
        val targets = data.factsByRelease.values.filter { it.country in common }
        repeat(TRIES) {
            val target = targets.random(random)
            val correct = target.country ?: return@repeat
            val options = (common.filter { it != correct }.shuffled(random).take(OPTIONS - 1) + correct).shuffled(random)
            val question = QuizQuestion(
                QuizType.Pressing, QuizVariant.COUNTRY, listOf(target.record.item(reveal = correct)),
                options.map { QuizItem(it) }, options.indexOf(correct), 1,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Which record Discogs' community wants, has or rates highest among 2–4; the harder, the closer the numbers. */
    private fun mostWanted(data: QuizData, random: Random, avoid: Set<String>, level: Int?, variant: String): QuizQuestion? {
        fun metric(f: RecordFacts): Double? = f.community?.let { c ->
            when (variant) {
                QuizVariant.WANT -> c.want?.takeIf { it > 0 }?.toDouble()
                QuizVariant.HAVE -> c.have?.takeIf { it > 0 }?.toDouble()
                // A rating of a handful of people says little.
                else -> c.rating?.takeIf { (c.ratingCount ?: 0) >= MIN_RATINGS }
            }
        }
        val pool = data.factsByRelease.values.filter { metric(it) != null }
        if (pool.size < OPTIONS) return null
        repeat(TRIES) {
            val difficulty = random.level(level)
            val count = 2 + difficulty
            val picks = pool.pick(random, count)
            if (picks.isEmpty() || picks.map { it.record.title.lowercase() }.distinct().size < count) return@repeat
            val values = picks.mapNotNull { metric(it) }
            if (values.size != picks.size) return@repeat
            val sorted = values.sortedDescending()
            val enough = if (variant == QuizVariant.RATING) sorted[0] - sorted[1] >= listOf(0.4, 0.2, 0.08)[difficulty] else sorted[0] >= sorted[1] * listOf(2.0, 1.4, 1.1)[difficulty]
            if (!enough) return@repeat
            val shown = values.map { if (variant == QuizVariant.RATING) "%.2f".format(java.util.Locale.ROOT, it) else it.toLong().toString() }
            val question = QuizQuestion(
                QuizType.MostWanted, variant, emptyList(), picks.mapIndexed { i, f -> f.record.item(reveal = shown[i]) }, values.indexOf(sorted[0]), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    // --- Artists, from MusicBrainz and Discogs ---

    /** The country an artist is from (ISO code); the wrong ones are countries of other artists of the collection. */
    private fun artistOrigin(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        if (level != null && level != 1) return null
        val withCountry = data.artistEntries.values.filter { it.info.country.isNotBlank() }
        val countries = withCountry.groupingBy { it.info.country }.eachCount().keys.toList()
        if (countries.size < OPTIONS) return null
        repeat(TRIES) {
            val artist = withCountry.random(random)
            val record = data.byRelease[artist.release] ?: return@repeat
            val options = (countries.filter { it != artist.info.country }.shuffled(random).take(OPTIONS - 1) + artist.info.country).shuffled(random)
            val question = QuizQuestion(
                QuizType.ArtistOrigin, QuizVariant.NONE, listOf(QuizItem(artist.name, ref = QuizRef.Artist(artist.id)), record.item()),
                options.map { QuizItem(it) }, options.indexOf(artist.info.country), 1,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Which of 2–4 artists was born (a person) or formed (a band) first or last; the harder, the closer. */
    private fun artistBorn(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val pool = data.artistEntries.values.filter { it.info.beginYear != null && (it.info.type == "Person" || it.info.type == "Group") }
        if (pool.size < OPTIONS) return null
        val earlier = random.nextBoolean()
        repeat(TRIES) {
            val difficulty = random.level(level)
            val count = 2 + difficulty
            val picks = pool.pick(random, count)
            if (picks.isEmpty() || picks.map { it.name.lowercase() }.distinct().size < count) return@repeat
            val years = picks.mapNotNull { it.info.beginYear }
            if (years.size != picks.size) return@repeat
            val best = if (earlier) years.min() else years.max()
            if (years.count { it == best } != 1) return@repeat
            val gap = years.filter { it != best }.minOf { abs(it - best) }
            if (gap < listOf(15, 6, 2)[difficulty]) return@repeat
            val question = QuizQuestion(
                QuizType.ArtistBorn, if (earlier) QuizVariant.EARLIER else QuizVariant.LATER, emptyList(),
                picks.map { QuizItem(it.name, cover = data.byRelease[it.release]?.cover, ref = QuizRef.Artist(it.id), reveal = it.info.beginYear.toString()) },
                years.indexOf(best), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Three members of a band and one person who is not (the harder, the more they are credited on the band's records). */
    private fun notMember(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val bands = data.bands.filterKeys { it in data.mainReleases }.entries.toList()
        val everyMember = data.bands.values.flatMap { it.members }.distinct()
        if (bands.isEmpty() || everyMember.size < OPTIONS) return null
        repeat(TRIES) {
            val (id, band) = bands.random(random).toPair()
            val members = band.members.shuffled(random).take(OPTIONS - 1)
            val memberNames = band.members.map(::personKey).toSet()
            fun outsider(name: String) = personKey(name) !in memberNames && band.members.none { m -> personKey(m).let { it.contains(personKey(name)) || personKey(name).contains(it) } }
            val difficulty = random.level(level)
            val release = data.mainReleases.getValue(id).firstOrNull { it in data.byRelease } ?: return@repeat
            // Near: people credited on the band's own records who are not members; far: members of other bands.
            val near = if (difficulty == 0) emptyList() else data.mainReleases.getValue(id).flatMap { r -> data.playersOf[r].orEmpty() }.mapNotNull { data.names[it] }.distinct().filter(::outsider).shuffled(random)
            val outside = (near + everyMember.filter(::outsider).shuffled(random)).firstOrNull() ?: return@repeat
            val options = (members + outside).shuffled(random)
            val record = data.byRelease.getValue(release)
            val question = QuizQuestion(
                QuizType.NotMember, QuizVariant.NONE, listOf(QuizItem(band.name, ref = QuizRef.Artist(id)), record.item()),
                options.map { QuizItem(it) }, options.indexOf(outside), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** A person's name without case, accents and punctuation, to compare spellings. */
    private fun personKey(name: String): String = QuizData.normalizeTrack(name)


    // --- Degrees of separation ---

    /** Degrees of separation between two musicians of the credits; the correct option carries the chain of people as its answer. */
    private fun separation(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val people = data.releasesOf.filterValues { it.size >= 4 }.keys.toList()
        if (people.size < 2) return null
        repeat(TRIES) {
            val (a, b) = people.shuffled(random).take(2)
            val result = data.separation.find(a, b) ?: return@repeat
            val degrees = result.degrees
            if (degrees < 1) return@repeat
            val difficulty = random.level(level)
            // Easy: the other numbers are spread, hard: they are the neighbours.
            val around = (1..MAX_DEGREES).filter { it != degrees }.sortedBy { abs(it - degrees) }
            val wrong = (if (difficulty == 2) around.take(OPTIONS - 1) else around.shuffled(random).take(OPTIONS - 1))
            if (wrong.size < OPTIONS - 1 || degrees > MAX_DEGREES) return@repeat
            val shown = (wrong + degrees).sorted()
            val chain = result.people.joinToString(" → ") { it.name }
            val question = QuizQuestion(
                QuizType.Separation, QuizVariant.NONE, listOf(data.personItem(a), data.personItem(b)),
                shown.map { QuizItem(it.toString(), reveal = if (it == degrees) chain else "") }, shown.indexOf(degrees), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    // --- You: the listening log ---

    /** Questions on the log, asked only once it has [MIN_LISTENS] listens in it. Weights: a full listen is 1, a half one 0.5. */
    private fun listenStats(data: QuizData, random: Random, avoid: Set<String>, level: Int?, variant: String): QuizQuestion? {
        if (data.listenWeight.values.sum() < MIN_LISTENS) return null
        return when (variant) {
            QuizVariant.MOST -> mostListened(data, random, avoid, level)
            QuizVariant.NEVER -> notListened(data, random, avoid, level)
            QuizVariant.DECADE -> listenDecade(data, random, avoid, level)
            QuizVariant.RECENT -> listenRecency(data, random, avoid, level, recent = true)
            QuizVariant.OLDEST -> listenRecency(data, random, avoid, level, recent = false)
            else -> listenWeekday(data, random, avoid, level)
        }
    }

    /** The record played most among 2–4; the harder, the closer. */
    private fun mostListened(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val pool = data.listenWeight.keys.mapNotNull { data.byRelease[it] }
        if (pool.size < OPTIONS) return null
        repeat(TRIES) {
            val difficulty = random.level(level)
            val picks = pool.pick(random, 2 + difficulty)
            if (picks.isEmpty() || picks.map { it.title.lowercase() }.distinct().size < picks.size) return@repeat
            val weights = picks.map { data.listenWeight.getValue(it.releaseId) }
            val sorted = weights.sortedDescending()
            if (sorted[0] <= sorted[1] || sorted[0] < sorted[1] * listOf(2.0f, 1.4f, 1.15f)[difficulty]) return@repeat
            val question = QuizQuestion(
                QuizType.ListenStats, QuizVariant.MOST, emptyList(), picks.mapIndexed { i, r -> r.item(reveal = weights[i].toString()) }, weights.indexOf(sorted[0]), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Three records played and one that is not in the log (the data's "never"). */
    private fun notListened(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val played = data.listenWeight.keys.mapNotNull { data.byRelease[it] }
        val never = data.releases.filter { it.releaseId !in data.listenWeight }
        if (played.size < OPTIONS - 1 || never.isEmpty()) return null
        repeat(TRIES) {
            val picks = played.pick(random, OPTIONS - 1)
            val difficulty = random.level(level)
            val similar = if (difficulty == 0) emptyList() else never.filter { r -> r.genres.any { g -> picks.any { g in it.genres } } }
            val missing = (similar.ifEmpty { never }).random(random)
            val options = (picks + missing).shuffled(random)
            if (options.map { it.title.lowercase() }.distinct().size < OPTIONS) return@repeat
            val question = QuizQuestion(
                QuizType.ListenStats, QuizVariant.NEVER, emptyList(),
                options.map { r -> r.item(reveal = (data.listenWeight[r.releaseId] ?: 0f).toString()) }, options.indexOf(missing), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Which of two decades you play more records from; the closer, the harder. */
    private fun listenDecade(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val byDecade = HashMap<Int, Float>()
        data.listenWeight.forEach { (release, weight) -> data.byRelease[release]?.decade?.let { byDecade.merge(it, weight, Float::plus) } }
        val decades = byDecade.filterValues { it >= 2f }.keys.toList()
        if (decades.size < 2) return null
        repeat(TRIES) {
            val (a, b) = decades.shuffled(random).take(2)
            val high = maxOf(byDecade.getValue(a), byDecade.getValue(b))
            val low = minOf(byDecade.getValue(a), byDecade.getValue(b))
            if (high == low) return@repeat
            val difficulty = when { high >= low * 2 -> 0; high >= low * 1.4f -> 1; else -> 2 }
            if (level != null && difficulty != level) return@repeat
            val question = QuizQuestion(
                QuizType.ListenStats, QuizVariant.DECADE, emptyList(),
                listOf(a, b).map { QuizItem(it.toString(), reveal = byDecade.getValue(it).toString()) }, if (byDecade.getValue(a) > byDecade.getValue(b)) 0 else 1, difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** The weekday you play most records on, among 4 days. */
    private fun listenWeekday(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val timing = ListeningTiming.of(data.listens.filter { it.releaseId in data.byRelease }, data.zone)
        repeat(TRIES) {
            val days = java.time.DayOfWeek.entries.shuffled(random).take(OPTIONS)
            val weights = days.map { timing.day(it) }
            val sorted = weights.sortedDescending()
            if (sorted[0] <= sorted[1] || sorted[0] < 1f) return@repeat
            val difficulty = when { sorted[0] >= sorted[1] * 1.8f -> 0; sorted[0] >= sorted[1] * 1.3f -> 1; else -> 2 }
            if (level != null && difficulty != level) return@repeat
            val question = QuizQuestion(
                QuizType.ListenStats, QuizVariant.WEEKDAY, emptyList(),
                days.mapIndexed { i, d -> QuizItem(d.name, reveal = weights[i].toString()) }, weights.indexOf(sorted[0]), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    // --- You: purchases and value ---

    /** Questions on what copies cost and are worth, where and when they were bought. Only purchases without anything to review (no doubt on price, shop or date). */
    private fun money(data: QuizData, random: Random, avoid: Set<String>, level: Int?, variant: String): QuizQuestion? = when (variant) {
        QuizVariant.PAID -> mostMoney(data, random, avoid, level, variant) { it.paidCents?.takeIf { cents -> cents > 0 && it.purchase?.needsReview == false } }
        QuizVariant.WORTH -> mostMoney(data, random, avoid, level, variant) { it.value?.cents?.takeIf { cents -> cents > 0 } }
        QuizVariant.SHOP -> boughtAt(data, random, avoid, level)
        else -> boughtYear(data, random, avoid, level)
    }

    /** The copy that cost (or is worth) most among 2–4; the harder, the closer. [cents] gives the figure of a copy. */
    private fun mostMoney(data: QuizData, random: Random, avoid: Set<String>, level: Int?, variant: String, cents: (CopyMoney) -> Int?): QuizQuestion? {
        val pool = data.copies.distinctBy { it.releaseId }.filter { data.money[it.key]?.let(cents) != null }
        if (pool.size < OPTIONS) return null
        repeat(TRIES) {
            val difficulty = random.level(level)
            val picks = pool.pick(random, 2 + difficulty)
            if (picks.isEmpty() || picks.map { it.title.lowercase() }.distinct().size < picks.size) return@repeat
            val values = picks.mapNotNull { cents(data.money.getValue(it.key)) }
            if (values.size != picks.size) return@repeat
            val sorted = values.sortedDescending()
            if (sorted[0] <= sorted[1] || sorted[0] < sorted[1] * listOf(2.0, 1.4, 1.15)[difficulty]) return@repeat
            val question = QuizQuestion(
                QuizType.Money, variant, emptyList(), picks.mapIndexed { i, r -> r.item(reveal = values[i].toString()) }, values.indexOf(sorted[0]), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** The shop a copy was bought in, among shops where at least two copies were bought. */
    private fun boughtAt(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        if (level != null && level != 1) return null
        val bought = data.copies.filter { c -> data.money[c.key]?.purchase?.let { it.kind == PurchaseKind.Purchased && it.shop != null && !it.needsReview } == true }
        val shopOf = { c: RecordSummary -> data.money[c.key]?.purchase?.shop?.name }
        val shops = bought.mapNotNull(shopOf).groupingBy { it }.eachCount().filterValues { it >= 2 }.keys.toList()
        if (shops.size < OPTIONS) return null
        val targets = bought.filter { shopOf(it) in shops }
        repeat(TRIES) {
            val target = targets.random(random)
            val purchase = data.money.getValue(target.key).purchase ?: return@repeat
            val correct = purchase.shop?.name ?: return@repeat
            val options = (shops.filter { it != correct }.shuffled(random).take(OPTIONS - 1) + correct).shuffled(random)
            val question = QuizQuestion(
                QuizType.Money, QuizVariant.SHOP, listOf(target.item(reveal = purchase.date?.toString().orEmpty())),
                options.map { QuizItem(it) }, options.indexOf(correct), 1,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** The year a copy was bought in; the harder, the closer the wrong years. Options in order. */
    private fun boughtYear(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val bought = data.copies.filter { c -> data.money[c.key]?.purchase?.let { it.date != null && !it.needsReview } == true }
        if (bought.size < OPTIONS) return null
        val years = bought.mapNotNull { data.money[it.key]?.purchase?.date?.year }
        if (years.isEmpty()) return null
        val low = years.min()
        val high = years.max()
        repeat(TRIES) {
            val target = bought.random(random)
            val purchase = data.money.getValue(target.key).purchase ?: return@repeat
            val correct = purchase.date?.year ?: return@repeat
            val difficulty = random.level(level)
            val wrong = listOf(6..20, 3..8, 1..3)[difficulty].flatMap { listOf(correct - it, correct + it) }.filter { it in low..high }.shuffled(random).take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val shown = (wrong + correct).sorted()
            val question = QuizQuestion(
                QuizType.Money, QuizVariant.BOUGHT_YEAR, listOf(target.item(reveal = purchase.date.toString())),
                shown.map { QuizItem(it.toString()) }, shown.indexOf(correct), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }


    // --- Ages, birth year, arrivals, producers, links, top musicians, cover titles ---

    /** How old an artist (a person, born in a known year) turned in the year of a record of theirs: exact, no birthday needed. */
    private fun ageAtRelease(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val pairs = data.artistEntries.values.filter { it.info.type == "Person" && it.info.beginYear != null }.flatMap { artist ->
            data.mainReleases[artist.id].orEmpty().mapNotNull { release ->
                val record = data.byRelease[release] ?: return@mapNotNull null
                val date = data.dateOf(record) ?: return@mapNotNull null
                val born = artist.info.beginYear ?: return@mapNotNull null
                val age = date.year - born
                if (age in 10..90) Triple(artist, record, date) to age else null
            }
        }
        if (pairs.isEmpty()) return null
        repeat(TRIES) {
            val (triple, age) = pairs.random(random)
            val (artist, record, date) = triple
            val difficulty = random.level(level)
            val wrong = listOf(6..20, 3..8, 1..3)[difficulty].flatMap { listOf(age - it, age + it) }.filter { it in 8..95 }.shuffled(random).take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val ages = (wrong + age).sorted()
            val question = QuizQuestion(
                QuizType.AgeAtRelease, QuizVariant.NONE,
                listOf(QuizItem(artist.name, ref = QuizRef.Artist(artist.id), reveal = artist.info.beginYear.toString()), record.item(reveal = date.toString())),
                ages.map { QuizItem(it.toString()) }, ages.indexOf(age), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Which record came out in the year the user was born: one of that year among others (the harder, the closer their years). */
    private fun bornYear(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val born = data.birthYear ?: return null
        val of = data.dated.filter { it.second.year == born }
        val others = data.dated.filter { it.second.year != born }
        if (of.isEmpty() || others.size < OPTIONS - 1) return null
        repeat(TRIES) {
            val difficulty = random.level(level)
            val (target, date) = of.random(random)
            val reach = listOf(100, 8, 3)[difficulty]
            val wrong = others.filter { abs(it.second.year - born) <= reach }.shuffled(random).distinctBy { it.first.title.lowercase() }
                .filter { it.first.title.lowercase() != target.title.lowercase() }.take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val options = (wrong.map { it.first to it.second } + (target to date)).shuffled(random)
            val question = QuizQuestion(
                QuizType.BornYear, QuizVariant.NONE, listOf(QuizItem(born.toString())),
                options.map { (r, d) -> r.item(reveal = d.toString()) }, options.indexOfFirst { it.first === target }, difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Which of 2–4 copies entered the collection last or first, or was bought last or first; dates must tell them apart, the harder, the closer. */
    private fun arrival(data: QuizData, random: Random, avoid: Set<String>, level: Int?, variant: String): QuizQuestion? {
        val bought = variant == QuizVariant.LAST_BOUGHT || variant == QuizVariant.FIRST_BOUGHT
        val last = variant == QuizVariant.LAST_ADDED || variant == QuizVariant.LAST_BOUGHT
        val pool: List<Pair<RecordSummary, PartialDate>> = data.copies.mapNotNull { copy ->
            val date = if (bought) {
                data.money[copy.key]?.purchase?.takeIf { it.kind == PurchaseKind.Purchased && !it.needsReview }?.date
            } else {
                PartialDate.parse(copy.dateAdded.take(10))
            }
            date?.let { copy to it }
        }.distinctBy { it.first.releaseId }
        if (pool.size < OPTIONS) return null
        repeat(TRIES) {
            val difficulty = random.level(level)
            val count = 2 + difficulty
            val picks = pool.pick(random, count)
            if (picks.isEmpty() || picks.map { it.first.title.lowercase() }.distinct().size < count) return@repeat
            val extreme = picks.indices.firstOrNull { i ->
                picks.indices.all { j -> j == i || compareDates(picks[i].second, picks[j].second)?.let { if (last) it > 0 else it < 0 } == true }
            } ?: return@repeat
            val gapDays = picks.indices.filter { it != extreme }.minOf { abs(java.time.temporal.ChronoUnit.DAYS.between(picks[extreme].second.start, picks[it].second.start)) }
            if (gapDays < listOf(365L, 90L, 7L)[difficulty]) return@repeat
            val question = QuizQuestion(
                QuizType.Arrival, variant, emptyList(), picks.map { (r, d) -> r.item(reveal = d.toString()) }, extreme, difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Who produced a record; the wrong ones are not credited as producers on it (the harder, the more are credited on it with another role). */
    private fun whoProduced(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val releases = data.producersOf.filterValues { it.isNotEmpty() }.keys.filter { it in data.byRelease }
        val producers = data.producersOf.values.flatten().toSet()
        if (releases.isEmpty() || producers.size < OPTIONS) return null
        repeat(TRIES) {
            val release = releases.random(random)
            val record = data.byRelease.getValue(release)
            val own = data.producersOf.getValue(release)
            val correct = own.random(random)
            val difficulty = random.level(level)
            val artists = data.mainArtists[release].orEmpty().map { it.first }.toSet()
            val near = data.peopleOf[release].orEmpty().filter { it !in own && it !in artists }.shuffled(random)
            val far = producers.filter { it !in own && it !in artists && release !in data.releasesOf[it].orEmpty() }.shuffled(random)
            val wrong = (near.take(difficulty) + far).distinctBy { data.names[it] }.filter { data.names[it] != data.names[correct] }.take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val options = (wrong + correct).shuffled(random)
            val question = QuizQuestion(
                QuizType.WhoProduced, QuizVariant.NONE, listOf(record.item()),
                options.map { data.personItem(it).copy(reveal = data.roleLine(it, release)) }, options.indexOf(correct), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /**
     * Who played with both people, in a different record each: the person in the middle of a chain of two degrees. The wrong ones share no record
     * with both (the harder, the more share one with the first).
     */
    private fun linkPerson(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val people = data.releasesOf.filterValues { it.size >= 4 }.keys.toList()
        if (people.size < OPTIONS + 2) return null
        fun peopleWith(id: Long) = data.releasesOf[id].orEmpty().flatMapTo(HashSet()) { data.peopleOf[it].orEmpty() }
        repeat(TRIES) {
            val (a, b) = people.shuffled(random).take(2)
            val result = data.separation.find(a, b) ?: return@repeat
            if (result.degrees != 2) return@repeat
            val middle = result.people[1].id
            val withA = peopleWith(a)
            val withB = peopleWith(b)
            val difficulty = random.level(level)
            val none = people.filter { it != a && it != b && !(it in withA && it in withB) }
            val near = none.filter { it in withA }.shuffled(random)
            val far = none.filter { it !in withA }.shuffled(random)
            val wrong = (near.take(difficulty) + far).distinctBy { data.names[it] }.filter { data.names[it] != data.names[middle] }.take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val options = (wrong + middle).shuffled(random)
            val records = result.hops.mapNotNull { data.byRelease[it.releaseId]?.title }
            val question = QuizQuestion(
                QuizType.LinkPerson, QuizVariant.NONE, listOf(data.personItem(a), data.personItem(b)),
                options.map { id -> data.personItem(id).copy(reveal = if (id == middle) records.joinToString(" · ") else "") }, options.indexOf(middle), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Which of four musicians played on most records of the collection (not as their artist): a strict maximum, the harder, the closer. */
    private fun topMusician(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val pool = data.playerReleases.filterValues { it.size >= 3 }.keys.filter { it in data.names }
        if (pool.size < OPTIONS) return null
        repeat(TRIES) {
            val difficulty = random.level(level)
            val picks = pool.pick(random, OPTIONS)
            if (picks.isEmpty() || picks.map { data.names[it] }.distinct().size < OPTIONS) return@repeat
            val counts = picks.map { data.playerReleases.getValue(it).size }
            val sorted = counts.sortedDescending()
            if (sorted[0] == sorted[1] || sorted[0] < sorted[1] * listOf(2.0, 1.4, 1.15)[difficulty]) return@repeat
            val question = QuizQuestion(
                QuizType.TopMusician, QuizVariant.NONE, emptyList(),
                picks.mapIndexed { i, id -> data.personItem(id).copy(reveal = counts[i].toString()) }, counts.indexOf(sorted[0]), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** A detail of a cover, and the titles to choose from (no covers beside them): the harder, the more are by the same artist or genre. */
    private fun coverTitle(data: QuizData, random: Random, avoid: Set<String>, level: Int?): QuizQuestion? {
        val pool = data.releases.filter { it.cover != null }
        if (pool.size < OPTIONS) return null
        repeat(TRIES) {
            val target = pool.random(random)
            val difficulty = random.level(level)
            val sameArtist = pool.filter { it.releaseId != target.releaseId && it.artist == target.artist }
            val sameGenre = pool.filter { r -> r.releaseId != target.releaseId && r.genres.any { it in target.genres } }
            val preferred = when (difficulty) { 0 -> emptyList(); 1 -> sameGenre; else -> sameArtist + sameGenre }
            val wrong = (preferred.shuffled(random) + pool.filter { it.releaseId != target.releaseId }.shuffled(random))
                .distinctBy { it.title.lowercase() }.filter { it.title.lowercase() != target.title.lowercase() }.take(OPTIONS - 1)
            if (wrong.size < OPTIONS - 1) return@repeat
            val options = (wrong + target).shuffled(random)
            val size = CROP_SIZES[difficulty]
            val crop = QuizCrop(random.nextFloat() * (0.76f - size) + 0.12f, random.nextFloat() * (0.76f - size) + 0.12f, size)
            val question = QuizQuestion(
                QuizType.CoverTitle, QuizVariant.NONE,
                listOf(target.item(reveal = (target.originalYear ?: target.year)?.toString().orEmpty()).copy(crop = crop)),
                options.map { QuizItem(it.title, secondary = it.artist, ref = QuizRef.Record(it.key)) }, options.indexOf(target), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    /** Which of 2–4 records you played most recently (or longest ago, [recent] false); days must tell them apart, the harder, the closer. */
    private fun listenRecency(data: QuizData, random: Random, avoid: Set<String>, level: Int?, recent: Boolean): QuizQuestion? {
        val pool = data.lastListen.keys.mapNotNull { data.byRelease[it] }
        if (pool.size < OPTIONS) return null
        repeat(TRIES) {
            val difficulty = random.level(level)
            val picks = pool.pick(random, 2 + difficulty)
            if (picks.isEmpty() || picks.map { it.title.lowercase() }.distinct().size < picks.size) return@repeat
            val days = picks.map { data.lastListen.getValue(it.releaseId) }
            val best = if (recent) days.max() else days.min()
            if (days.count { it == best } != 1) return@repeat
            val gap = days.filter { it != best }.minOf { abs(java.time.temporal.ChronoUnit.DAYS.between(best, it)) }
            if (gap < listOf(60L, 14L, 3L)[difficulty]) return@repeat
            val question = QuizQuestion(
                QuizType.ListenStats, if (recent) QuizVariant.RECENT else QuizVariant.OLDEST, emptyList(),
                picks.mapIndexed { i, r -> r.item(reveal = days[i].toString()) }, days.indexOf(best), difficulty,
            )
            if (question.key !in avoid) return question
        }
        return null
    }

    // --- Helpers ---

    /** The difficulty of a question: the wanted one, else any. */
    private fun Random.level(wanted: Int?): Int = wanted ?: nextInt(3)

    /** One of the two wordings of a type, chosen at random; the other when the first can't be made. */
    private fun eitherFirst(random: Random, a: () -> QuizQuestion?, b: () -> QuizQuestion?): QuizQuestion? =
        if (random.nextBoolean()) a() ?: b() else b() ?: a()

    private fun <T> List<T>.pick(random: Random, count: Int): List<T> = if (size < count) emptyList() else shuffled(random).take(count)

    private fun RecordSummary.item(reveal: String = "") =
        QuizItem(text = title, secondary = artist, cover = cover, ref = QuizRef.Record(key), reveal = reveal)

    private fun QuizData.personItem(id: Long) = QuizItem(text = names.getValue(id), ref = QuizRef.Artist(id))

    /** An artist as an option: the page behind it is known only when the record has one main artist. */
    private fun QuizData.artistItem(record: RecordSummary): QuizItem {
        val main = mainArtists[record.releaseId].orEmpty()
        return QuizItem(text = record.artist, ref = main.singleOrNull()?.let { QuizRef.Artist(it.first) })
    }

    /** What [person] is in [release], for the answer: "Artista principale" marker for a main artist, else the roles. */
    private fun QuizData.roleLine(person: Long, release: Long): String =
        if (release in mainReleases[person].orEmpty()) QuizReveal.MAIN else credits[person]?.get(release)?.joinToString(", ").orEmpty()

    /** The record names [name] among its credited people or its artist. */
    private fun RecordSummary.mentions(name: String): Boolean =
        artist.contains(name, ignoreCase = true) || creditNames.any { it.equals(name, ignoreCase = true) }

    /** What [person] plays on [release], as Discogs words it. */
    private fun QuizData.played(person: Long, release: Long): String = instruments[person]?.get(release)?.values?.joinToString(", ").orEmpty()

    /** Instruments [person] doesn't play (nor anything that shares a word with what they play): safe wrong answers next to [correct]. */
    private fun QuizData.wrongInstruments(person: Long, correct: String, random: Random): List<String>? {
        val taken = personInstruments[person].orEmpty().flatMapTo(HashSet()) { QuizInstruments.tokens(it) } + QuizInstruments.tokens(correct)
        val chosen = mutableListOf<String>()
        val used = HashSet(taken)
        instrumentPool.shuffled(random).forEach { candidate ->
            val words = QuizInstruments.tokens(candidate)
            if (chosen.size < OPTIONS - 1 && words.isNotEmpty() && !QuizInstruments.isVoice(candidate) && words.none { it in used }) {
                chosen += candidate
                used += words
            }
        }
        return chosen.takeIf { it.size == OPTIONS - 1 }
    }
}
