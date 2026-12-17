package com.ilsecondodasinistra.discography.feature.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.QuizRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.model.CopyMoney
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import com.ilsecondodasinistra.discography.core.model.QuizAnswer
import com.ilsecondodasinistra.discography.core.model.LyricsOrigin
import com.ilsecondodasinistra.discography.core.model.QuizCategory
import com.ilsecondodasinistra.discography.core.model.QUIZ_DEFAULT_ROUND
import com.ilsecondodasinistra.discography.core.model.QuizData
import com.ilsecondodasinistra.discography.core.model.QuizGenerator
import com.ilsecondodasinistra.discography.core.model.QuizLevel
import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import com.ilsecondodasinistra.discography.core.model.QuizScore
import com.ilsecondodasinistra.discography.core.model.QuizStats
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.model.reviewQuestions
import com.ilsecondodasinistra.discography.core.model.valueFor
import kotlin.random.Random
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class QuizPhase { Start, Question, Summary }

data class QuizUiState(
    val phase: QuizPhase = QuizPhase.Start,
    /** Questions are being made. */
    val loading: Boolean = false,
    /** The collection and the chosen categories can't give a question. */
    val unavailable: Boolean = false,
    val categories: Set<QuizCategory> = QuizCategory.entries.toSet(),
    /** Which artists the lyric questions are about (none = no lyric questions). */
    val lyricsOrigins: Set<LyricsOrigin> = LyricsOrigin.entries.toSet(),
    /** Mixed, or only easy, medium or hard questions. */
    val level: QuizLevel = QuizLevel.Mixed,
    /** The length a round has when started from the start page. */
    val roundLength: Int = QUIZ_DEFAULT_ROUND,
    val question: QuizQuestion? = null,
    /** Number of the current question in the round, from 1. */
    val number: Int = 0,
    /** Questions of the round being played (a review has as many as there are to review). */
    val roundSize: Int = QUIZ_DEFAULT_ROUND,
    /** The round being played asks again the questions answered wrong. */
    val reviewing: Boolean = false,
    /** Index of the option picked, null until the user answers. */
    val chosen: Int? = null,
    /** What was answered in this round. */
    val round: List<QuizAnswer> = emptyList(),
    /** Everything answered so far, for the start page. */
    val overall: QuizScore = QuizScore(0, 0),
    /** Questions of the history that can be asked again (answered wrong, and not right since). */
    val wrongCount: Int = 0,
    /** [QuizQuestion.reportKey]s the user reported: never asked again. */
    val reported: Set<String> = emptySet(),
)

class QuizViewModel constructor(
    private val loader: QuizDataLoader,
    private val cropper: CoverCropper,
    private val quiz: QuizRepository,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    private val session = MutableStateFlow(QuizUiState())

    /** Built once, while the start page is on screen: the whole collection indexed. */
    private val data = viewModelScope.async(Dispatchers.Default, start = CoroutineStart.LAZY) { loader.load() }

    /** The collection as the questions are made from it; also what the sheets of the answers read. */
    suspend fun data(): QuizData = data.await()

    private var sessionStart = 0L

    /** The questions a review asks, in order. */
    private val reviewQueue = ArrayDeque<QuizQuestion>()

    init {
        // The collection is indexed while the start page is on screen, so that "Inizia" doesn't wait.
        data.start()
    }

    val uiState: StateFlow<QuizUiState> = combine(session, preferences.preferences, quiz.observe()) { state, prefs, answers ->
        state.copy(
            categories = prefs.quizCategories,
            lyricsOrigins = prefs.quizLyricsOrigins,
            level = prefs.quizDifficulty,
            roundLength = prefs.quizRoundSize,
            reported = prefs.quizReported,
            overall = QuizStats(answers).total,
            wrongCount = reviewQuestions(answers).size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuizUiState())

    fun toggleCategory(category: QuizCategory) {
        val current = uiState.value.categories
        // At least one category stays on.
        val next = if (category in current) current - category else current + category
        if (next.isEmpty()) return
        viewModelScope.launch { preferences.setQuizCategories(next) }
    }

    /** The lyric questions about Italian / foreign artists on or off; both off = no lyric questions (at least one category of questions stays on). */
    fun toggleLyricsOrigin(origin: LyricsOrigin) {
        val current = uiState.value.lyricsOrigins
        val next = if (origin in current) current - origin else current + origin
        if (next.isEmpty() && (uiState.value.categories - QuizCategory.Lyrics).isEmpty()) return
        viewModelScope.launch { preferences.setQuizLyricsOrigins(next) }
    }

    fun setLevel(level: QuizLevel) {
        viewModelScope.launch { preferences.setQuizDifficulty(level) }
    }

    fun setRoundLength(size: Int) {
        viewModelScope.launch { preferences.setQuizRoundSize(size) }
    }

    /** The question is reported as wrong: its subject is not asked again. */
    fun report(question: QuizQuestion) {
        viewModelScope.launch { preferences.reportQuizQuestion(question.reportKey) }
    }

    /** Reported questions may come back. */
    fun restoreReported() {
        viewModelScope.launch { preferences.clearQuizReports() }
    }

    /** A new round with the settings of the moment (categories, difficulty, length): its answers are grouped by this start time. */
    fun start() = begin(review = false)

    /** A round that asks again the questions answered wrong (the latest ones, up to the length of a round). */
    fun startReview() = begin(review = true)

    private fun begin(review: Boolean) {
        if (session.value.loading) return
        sessionStart = System.currentTimeMillis()
        session.update { it.copy(round = emptyList(), number = 0, question = null, chosen = null, unavailable = false, loading = true, reviewing = review) }
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            reviewQueue.clear()
            val size = if (review) {
                reviewQueue += reviewQuestions(quiz.observe().first()).take(prefs.quizRoundSize)
                reviewQueue.size
            } else {
                prefs.quizRoundSize
            }
            session.update { it.copy(roundSize = size.coerceAtLeast(1)) }
            if (review && size == 0) session.update { it.copy(loading = false, phase = QuizPhase.Start, reviewing = false) } else ask()
        }
    }

    fun answer(index: Int) {
        val state = session.value
        val question = state.question ?: return
        if (state.chosen != null || index !in 0 until question.choices) return
        session.update { it.copy(chosen = index) }
        viewModelScope.launch {
            val saved = quiz.record(question, index, sessionStart)
            session.update { it.copy(round = it.round + saved) }
        }
    }

    /** The next question, or the summary after the last one of the round. */
    fun next() {
        val state = session.value
        if (state.chosen == null || state.loading) return
        if (state.number >= state.roundSize) {
            session.update { it.copy(phase = QuizPhase.Summary, question = null) }
        } else {
            session.update { it.copy(loading = true) }
            viewModelScope.launch { ask() }
        }
    }

    /** Back to the start page (after the summary). */
    fun leaveRound() {
        reviewQueue.clear()
        session.update { it.copy(phase = QuizPhase.Start, question = null, chosen = null, number = 0, round = emptyList(), unavailable = false, reviewing = false) }
    }

    /** Makes the next question of the round: from the review queue, or a new one from the collection. */
    private suspend fun ask() {
        val prefs = preferences.preferences.first()
        val question = if (session.value.reviewing) {
            reviewQueue.removeFirstOrNull()
        } else {
            val indexed = data.await()
            val types = QuizType.entries.filter { it.category in prefs.quizCategories }.toSet()
            val avoid = quiz.recentKeys() + session.value.round.map { it.question.key }
            val recent = session.value.round.sortedBy { it.askedAt }.map { it.question.type }
            val made = withContext(Dispatchers.Default) {
                QuizGenerator.next(indexed, types, Random.Default, avoid, prefs.quizDifficulty.level, recent, prefs.quizReported, prefs.quizFrequency, prefs.quizLyricsOrigins)
            }
            // The detail of a cover is picked by looking at the picture.
            made?.let { cropper.refine(it, Random.Default) }
        }
        session.update {
            if (question == null) it.copy(loading = false, unavailable = !it.reviewing, phase = QuizPhase.Start, reviewing = false)
            else it.copy(loading = false, unavailable = false, phase = QuizPhase.Question, question = question, number = it.number + 1, chosen = null)
        }
    }
}
