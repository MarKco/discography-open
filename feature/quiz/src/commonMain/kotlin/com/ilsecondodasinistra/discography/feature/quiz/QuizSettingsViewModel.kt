package com.ilsecondodasinistra.discography.feature.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.model.stepQuizFrequency
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QuizSettingsViewModel constructor(private val preferences: UserPreferencesRepository) : ViewModel() {
    /** The level of each type set away from 0. */
    val frequency: StateFlow<Map<QuizType, Int>> = preferences.preferences.map { it.quizFrequency }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** One step more (+1) or less (−1) often. */
    fun step(type: QuizType, delta: Int) {
        viewModelScope.launch { preferences.setQuizFrequency(type, stepQuizFrequency(frequency.value[type] ?: 0, delta)) }
    }

    fun reset() {
        viewModelScope.launch { preferences.resetQuizFrequency() }
    }
}
