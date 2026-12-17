package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuizStatsTest {
    private val zone = ZoneOffset.UTC
    private fun at(day: Int, hour: Int = 12) = LocalDate.of(2026, 10, day).atTime(hour, 0).toInstant(zone).toEpochMilli()

    private fun answer(id: Long, askedAt: Long, session: Long, type: QuizType, correct: Boolean, difficulty: Int = 1) = QuizAnswer(
        id, askedAt, session,
        QuizQuestion(type, "", emptyList(), listOf(QuizItem("a"), QuizItem("b")), correctIndex = 0, difficulty = difficulty),
        chosen = if (correct) 0 else 1,
    )

    private val answers = listOf(
        answer(1, at(1, 10), at(1, 10), QuizType.WhichFirst, true),
        answer(2, at(1, 11), at(1, 10), QuizType.WhichFirst, true),
        answer(3, at(1, 12), at(1, 10), QuizType.CoverArtist, false, difficulty = 2),
        answer(4, at(3), at(3), QuizType.CoverArtist, true, difficulty = 0),
        answer(5, at(3, 13), at(3), QuizType.YearCount, true),
    )

    private val stats = QuizStats(answers, zone)

    @Test
    fun totalsAndPercent() {
        assertEquals(QuizScore(5, 4), stats.total)
        assertEquals(80, stats.total.percent)
        assertNull(QuizScore(0, 0).percent)
    }

    @Test
    fun byTypeCategoryAndDifficulty() {
        assertEquals(listOf(QuizType.WhichFirst to QuizScore(2, 2), QuizType.CoverArtist to QuizScore(2, 1), QuizType.YearCount to QuizScore(1, 1)), stats.byType)
        assertEquals(listOf(QuizCategory.Chronology to QuizScore(2, 2), QuizCategory.Records to QuizScore(2, 1), QuizCategory.You to QuizScore(1, 1)), stats.byCategory)
        assertEquals(listOf(0 to QuizScore(1, 1), 1 to QuizScore(3, 3), 2 to QuizScore(1, 0)), stats.byDifficulty)
    }

    @Test
    fun streaksFollowTheOrderOfTheAnswers() {
        assertEquals(2, stats.bestStreak)
        assertEquals(2, stats.currentStreak)
        assertEquals(0, QuizStats(answers + answer(6, at(4), at(4), QuizType.YearCount, false), zone).currentStreak)
        assertEquals(0, QuizStats(emptyList(), zone).bestStreak)
    }

    @Test
    fun roundsLatestFirstAndDaysCounted() {
        assertEquals(listOf(at(3) to QuizScore(2, 2), at(1, 10) to QuizScore(3, 2)), stats.sessions.map { it.start to it.score })
        assertEquals(mapOf(LocalDate.of(2026, 10, 1) to 3, LocalDate.of(2026, 10, 3) to 2), stats.perDay)
    }

    @Test
    fun reviewAsksAgainTheLatestWrongAnswersOnceEach() {
        fun q(name: String) = QuizQuestion(QuizType.WhichFirst, "earlier", emptyList(), listOf(QuizItem(name), QuizItem("other")), correctIndex = 0)
        fun a(id: Long, at: Long, question: QuizQuestion, right: Boolean) = QuizAnswer(id, at, 0, question, if (right) 0 else 1)
        val x = q("x"); val y = q("y"); val z = q("z")
        val answers = listOf(
            a(1, 100, x, false), a(2, 200, y, false), a(3, 300, x, false),   // x wrong twice: once
            a(4, 150, z, false), a(5, 400, z, true),                            // z wrong, then right: no
        )
        assertEquals(listOf(x, y), reviewQuestions(answers))
        assertEquals(emptyList<QuizQuestion>(), reviewQuestions(emptyList()))
    }

    @Test
    fun isCorrectComparesTheChoiceWithTheRightOption() {
        assertEquals(true, answers[0].isCorrect)
        assertEquals(false, answers[2].isCorrect)
    }
}
