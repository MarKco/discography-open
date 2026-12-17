package com.ilsecondodasinistra.discography.feature.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.QuizRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.model.QuizAnswer
import com.ilsecondodasinistra.discography.core.model.QuizStats
import com.ilsecondodasinistra.discography.core.model.QuizData
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuizHistoryUiState(
    val loading: Boolean = true,
    val stats: QuizStats = QuizStats(emptyList()),
    /** The latest first. */
    val answers: List<QuizAnswer> = emptyList(),
)

class QuizHistoryViewModel constructor(
    quiz: QuizRepository,
    private val loader: QuizDataLoader,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {
    /** [com.ilsecondodasinistra.discography.core.model.QuizQuestion.reportKey]s reported as wrong. */
    val reported: StateFlow<Set<String>> = preferences.preferences.map { it.quizReported }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun report(reportKey: String) {
        viewModelScope.launch { preferences.reportQuizQuestion(reportKey) }
    }

    /** Read when an answer is tapped for the first time (the history itself doesn't need it). */
    private val data = viewModelScope.async(Dispatchers.Default, start = CoroutineStart.LAZY) { loader.load() }

    suspend fun data(): QuizData = data.await()

    val uiState: StateFlow<QuizHistoryUiState> = quiz.observe()
        .map { answers -> QuizHistoryUiState(loading = false, stats = QuizStats(answers), answers = answers) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuizHistoryUiState())
}
