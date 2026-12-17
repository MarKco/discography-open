package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class MoodTest {
    private fun tags(vararg t: Pair<String, Int>) = t.map { MoodTag(it.first, it.second) }

    @Test
    fun calmTagsGiveCalm() {
        assertEquals(listOf(Mood.Calm), MoodTags.classify(tags("ambient" to 100, "chillout" to 60, "electronic" to 20)).take(1))
    }

    @Test
    fun genreOnlyTagsSayNothing() {
        assertTrue(MoodTags.classify(tags("seen live" to 100, "british" to 50, "1970s" to 30)).isEmpty())
    }

    @Test
    fun atMostTwoMoodsAndTheWeakOneDrops() {
        val moods = MoodTags.classify(tags("heavy metal" to 100, "melancholy" to 40, "sad" to 30, "party" to 3))
        assertEquals(Mood.Energetic, moods.first())
        assertTrue(Mood.Party !in moods)
        assertTrue(moods.size <= 2)
    }

    @Test
    fun encodeDecodeRoundTrip() {
        assertEquals(listOf(Mood.Party, Mood.Calm), MoodTags.decode(MoodTags.encode(listOf(Mood.Party, Mood.Calm))))
        assertTrue(MoodTags.decode("").isEmpty())
    }

    private val zone = ZoneId.of("Europe/Rome")
    private fun at(day: Int, hour: Int) = ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun withoutHabitsTheDayPartDecides() {
        // 2026-12-02 is a Wednesday.
        assertEquals(Mood.Calm, MoodTiming.rank(emptyList(), emptyMap(), at(2, 21), zone).first())
        assertEquals(Mood.Energetic, MoodTiming.rank(emptyList(), emptyMap(), at(2, 9), zone).first())
        // Saturday evening.
        assertEquals(Mood.Party, MoodTiming.rank(emptyList(), emptyMap(), at(5, 21), zone).first())
    }

    @Test
    fun enoughListensMakeTheHabitWin() {
        val listens = (1..30).map { Listen(it.toLong(), 7, "7", at(1 + it % 3, 21) + it, 0, 0, 0, 1f, false) }
        val ranked = MoodTiming.rank(listens, mapOf(7L to listOf(Mood.Melancholy)), at(2, 21), zone)
        assertEquals(Mood.Melancholy, ranked.first())
    }
}
