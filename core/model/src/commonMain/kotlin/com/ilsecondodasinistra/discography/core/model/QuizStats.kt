package com.ilsecondodasinistra.discography.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How many questions of a [type] (or category) were answered and how many rightly. */
data class QuizScore(val answered: Int, val correct: Int) {
    /** 0–100; null when nothing was answered. */
    val percent: Int? get() = if (answered == 0) null else Math.round(correct * 100f / answered)
}

/**
 * The questions to ask again: those whose latest answer was wrong, newest first, each once. [answers] in any order.
 * A question answered wrong and later right is not asked again.
 */
fun reviewQuestions(answers: List<QuizAnswer>): List<QuizQuestion> =
    answers.sortedByDescending { it.askedAt }.distinctBy { it.question.key }.filterNot { it.isCorrect }.map { it.question }

/** One round: the answers given since [start] (epoch millis). */
data class QuizSession(val start: Long, val score: QuizScore)

/** Numbers on the answers given so far (pure: the screens only draw them). */
class QuizStats(answers: List<QuizAnswer>, private val zone: ZoneId = ZoneId.systemDefault()) {
    private val ordered = answers.sortedBy { it.askedAt }

    val total: QuizScore = score(ordered)

    /** Types with at least one answer, in the order of [QuizType]. */
    val byType: List<Pair<QuizType, QuizScore>> =
        QuizType.entries.mapNotNull { type -> ordered.filter { it.question.type == type }.takeIf { it.isNotEmpty() }?.let { type to score(it) } }

    val byCategory: List<Pair<QuizCategory, QuizScore>> =
        QuizCategory.entries.mapNotNull { category -> ordered.filter { it.question.type.category == category }.takeIf { it.isNotEmpty() }?.let { category to score(it) } }

    /** Easy, medium and hard questions (0, 1, 2) that were answered. */
    val byDifficulty: List<Pair<Int, QuizScore>> =
        (0..2).mapNotNull { level -> ordered.filter { it.question.difficulty == level }.takeIf { it.isNotEmpty() }?.let { level to score(it) } }

    /** Rounds, the latest first. */
    val sessions: List<QuizSession> =
        ordered.groupBy { it.sessionStart }.map { (start, list) -> QuizSession(start, score(list)) }.sortedByDescending { it.start }

    /** Right answers in a row up to the last one. */
    val currentStreak: Int = ordered.takeLastWhile { it.isCorrect }.size

    val bestStreak: Int = run {
        var best = 0
        var run = 0
        ordered.forEach { if (it.isCorrect) best = maxOf(best, ++run) else run = 0 }
        best
    }

    /** Days with at least one answer, with how many. */
    val perDay: Map<LocalDate, Int> = ordered.groupingBy { Instant.ofEpochMilli(it.askedAt).atZone(zone).toLocalDate() }.eachCount()

    private fun score(list: List<QuizAnswer>) = QuizScore(list.size, list.count { it.isCorrect })
}
