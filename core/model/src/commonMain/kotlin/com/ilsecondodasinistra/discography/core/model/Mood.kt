package com.ilsecondodasinistra.discography.core.model

import java.time.Instant
import java.time.ZoneId

/** The four moods a record can have, read from Last.fm tags. */
enum class Mood { Calm, Party, Melancholy, Energetic }

/** Last.fm tag with how many people used it (0..100 on the site). */
data class MoodTag(val name: String, val count: Int)

/** Decides the moods of a record from its Last.fm tags (album first, artist as fallback). Pure. */
object MoodTags {
    private val WORDS: Map<Mood, Map<String, Double>> = mapOf(
        Mood.Calm to mapOf(
            "chillout" to 1.0, "chill" to 1.0, "ambient" to 1.0, "relaxing" to 1.0, "relax" to 1.0, "mellow" to 1.0, "calm" to 1.0,
            "soft" to 0.8, "lounge" to 1.0, "downtempo" to 0.9, "easy listening" to 1.0, "soothing" to 1.0, "sleep" to 1.0,
            "new age" to 0.9, "slow" to 0.7, "quiet" to 0.9, "smooth jazz" to 0.9, "bossa nova" to 0.8, "acoustic" to 0.6,
            "piano" to 0.6, "classical" to 0.6, "folk" to 0.4, "singer-songwriter" to 0.4, "soft rock" to 0.6, "cool jazz" to 0.7, "jazz" to 0.3, "folk, world, & country" to 0.3, "chanson" to 0.4, "easy" to 0.5, "stage & screen" to 0.3,
        ),
        Mood.Party to mapOf(
            "dance" to 1.0, "party" to 1.0, "disco" to 1.0, "funk" to 0.9, "house" to 0.8, "club" to 0.9, "dancefloor" to 1.0,
            "groove" to 0.7, "upbeat" to 1.0, "feel good" to 1.0, "fun" to 0.8, "summer" to 0.7, "latin" to 0.6, "reggae" to 0.5,
            "ska" to 0.7, "eurodance" to 1.0, "techno" to 0.6, "electronic" to 0.4, "pop" to 0.3, "swing" to 0.5, "soul" to 0.3,
            "funk / soul" to 0.6, "hip hop" to 0.4, "italo-disco" to 1.0, "europop" to 0.8, "euro house" to 1.0, "hi nrg" to 1.0, "salsa" to 1.0, "samba" to 0.9, "mambo" to 0.9, "afrobeat" to 0.8, "big band" to 0.5, "electropop" to 0.6, "synthpop" to 0.5, "happy" to 0.9, "northern soul" to 0.6,
        ),
        Mood.Melancholy to mapOf(
            "sad" to 1.0, "melancholy" to 1.0, "melancholic" to 1.0, "depressive" to 1.0, "dark" to 0.8, "introspective" to 1.0,
            "emotional" to 0.8, "moody" to 0.9, "gloomy" to 1.0, "heartbreak" to 1.0, "sadness" to 1.0, "atmospheric" to 0.5,
            "post-rock" to 0.6, "shoegaze" to 0.6, "slowcore" to 1.0, "blues" to 0.6, "darkwave" to 0.8, "gothic" to 0.8,
            "trip-hop" to 0.5, "noir" to 0.7, "lonely" to 1.0, "nostalgic" to 0.7, "beautiful" to 0.3, "singer-songwriter" to 0.4,
            "doom metal" to 0.9, "gothic rock" to 1.0, "dark ambient" to 0.9, "neofolk" to 0.6, "lo-fi" to 0.4, "country blues" to 0.7, "singer/songwriter" to 0.4, "dream pop" to 0.5, "ballad" to 0.6, "cantautori" to 0.4,
        ),
        Mood.Energetic to mapOf(
            "energetic" to 1.0, "hard rock" to 0.9, "metal" to 0.9, "heavy metal" to 1.0, "punk" to 0.9, "hardcore" to 1.0,
            "thrash metal" to 1.0, "aggressive" to 1.0, "workout" to 1.0, "fast" to 0.8, "driving" to 0.8, "energy" to 1.0,
            "grunge" to 0.6, "industrial" to 0.6, "drum and bass" to 0.9, "high energy" to 1.0, "rock" to 0.35, "punk rock" to 0.9,
            "power metal" to 1.0, "speed metal" to 1.0, "instrumental" to 0.5, "math rock" to 0.7, "krautrock" to 0.5,
            "jazz fusion" to 0.5, "progressive rock" to 0.4, "prog rock" to 0.4, "grindcore" to 1.0, "death metal" to 1.0, "black metal" to 0.9, "thrash" to 1.0, "post-hardcore" to 0.9, "pop punk" to 0.8, "stoner rock" to 0.7, "noise" to 0.7, "breakbeat" to 0.7, "drum n bass" to 0.9, "hardstyle" to 1.0, "oi!" to 0.9, "garage rock" to 0.7, "hard bop" to 0.5,
        ),
    )

    /** A mood counts when its share of the tags' weight is at least this much, and at least half of the best mood's. */
    private const val MIN_SHARE = 0.12

    private const val MAX_MOODS = 2

    /** The moods of a record, strongest first; empty when the tags say nothing about mood. */
    fun classify(tags: List<MoodTag>): List<Mood> {
        val used = tags.filter { it.count > 0 }.sortedByDescending { it.count }.take(20)
        val total = used.sumOf { it.count.toDouble() }
        if (total <= 0.0) return emptyList()
        val scores = Mood.entries.associateWith { mood ->
            val words = WORDS.getValue(mood)
            used.sumOf { (words[it.name.trim().lowercase()] ?: 0.0) * it.count } / total
        }
        val best = scores.values.max()
        if (best < MIN_SHARE) return emptyList()
        return scores.entries.filter { it.value >= MIN_SHARE && it.value >= best / 2 }.sortedByDescending { it.value }.take(MAX_MOODS).map { it.key }
    }

    /** The genres and styles Discogs gives a record, as tags: a style says more than a genre, so it weighs more. */
    fun discogsTags(genres: List<String>, styles: List<String>): List<MoodTag> =
        styles.map { MoodTag(it, STYLE_WEIGHT) } + genres.map { MoodTag(it, GENRE_WEIGHT) }

    private const val STYLE_WEIGHT = 100
    private const val GENRE_WEIGHT = 40

    fun encode(moods: Collection<Mood>): String = moods.joinToString(",") { it.name }

    fun decode(text: String): List<Mood> = text.split(',').mapNotNull { n -> Mood.entries.firstOrNull { it.name == n.trim() } }
}

/**
 * Which mood to propose now: what the day part usually asks for, corrected by what the user really listens to at this time of day
 * (weighted listens of records whose mood is known). With few listens the habit is the default one.
 */
object MoodTiming {
    /** Listens at this time of day needed before the personal habit counts as much as the default one. */
    const val PERSONAL_MIN = 20

    private fun default(part: DayPart, weekendNight: Boolean): Map<Mood, Double> = when {
        weekendNight -> mapOf(Mood.Party to 3.0, Mood.Energetic to 1.5, Mood.Melancholy to 1.0, Mood.Calm to 0.5)
        part == DayPart.Morning -> mapOf(Mood.Energetic to 2.0, Mood.Calm to 1.5, Mood.Party to 1.0, Mood.Melancholy to 0.5)
        part == DayPart.Afternoon -> mapOf(Mood.Energetic to 2.0, Mood.Party to 1.5, Mood.Calm to 1.0, Mood.Melancholy to 1.0)
        part == DayPart.Evening -> mapOf(Mood.Calm to 2.0, Mood.Melancholy to 1.5, Mood.Party to 1.0, Mood.Energetic to 1.0)
        else -> mapOf(Mood.Calm to 2.5, Mood.Melancholy to 2.0, Mood.Energetic to 0.5, Mood.Party to 0.3)
    }

    /** Moods ordered from the best fit for [nowMillis] to the worst. */
    fun rank(listens: List<Listen>, moods: Map<Long, Collection<Mood>>, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): List<Mood> {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val part = DayPart.of(now.hour)
        val weekend = (now.dayOfWeek.value >= 5 && (part == DayPart.Evening || part == DayPart.LateEvening)) || (now.dayOfWeek.value == 6 && part == DayPart.Night)
        val base = default(part, weekend)
        val habit = HashMap<Mood, Double>()
        var seen = 0.0
        for (listen in listens) {
            val ms = moods[listen.releaseId] ?: continue
            if (ms.isEmpty() || DayPart.of(Instant.ofEpochMilli(listen.startedAt).atZone(zone).hour) != part) continue
            seen += listen.weight
            ms.forEach { habit.merge(it, listen.weight.toDouble() / ms.size, Double::plus) }
        }
        val trust = (seen / PERSONAL_MIN).coerceAtMost(1.0)
        val baseTotal = base.values.sum()
        val habitTotal = habit.values.sum().takeIf { it > 0 } ?: 1.0
        return Mood.entries.sortedByDescending { m ->
            (1 - trust) * (base.getValue(m) / baseTotal) + trust * ((habit[m] ?: 0.0) / habitTotal)
        }
    }
}
