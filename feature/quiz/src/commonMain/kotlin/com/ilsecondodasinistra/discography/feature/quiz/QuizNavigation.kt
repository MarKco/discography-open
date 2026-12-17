package com.ilsecondodasinistra.discography.feature.quiz

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Indovina": rounds of quiz questions drawn from the collection. [autoStart] = a round starts at once, with the last settings (the launcher shortcut). */
@Serializable
data class QuizKey(val autoStart: Boolean = false) : NavKey

/** The questions answered so far and the numbers on them. */
@Serializable
data object QuizHistoryKey : NavKey

/** How often each type of question comes up (Settings → Curiosità). */
@Serializable
data object QuizSettingsKey : NavKey

fun EntryProviderScope<NavKey>.quizEntries(
    onBack: () -> Unit,
    onHistoryClick: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
) {
    entry<QuizKey> { key -> QuizScreen(onBack, onHistoryClick, onRecordClick, onArtistClick, onSeparationClick, autoStart = key.autoStart) }
    entry<QuizSettingsKey> { QuizSettingsScreen(onBack) }
    entry<QuizHistoryKey> { QuizHistoryScreen(onBack, onRecordClick, onArtistClick, onSeparationClick) }
}
