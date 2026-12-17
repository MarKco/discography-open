package com.ilsecondodasinistra.discography.feature.settings

import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** [importUri]: a `.discography` file opened from outside the app, to import right away. */
@Serializable
data class SettingsKey(val importUri: String? = null) : NavKey

fun EntryProviderScope<NavKey>.settingsEntry(onBack: () -> Unit, onStatsClick: () -> Unit, onSeparationClick: () -> Unit, onQuizClick: () -> Unit, onQuizSettingsClick: () -> Unit, onLyricsSearchClick: () -> Unit, onRecognitionHistoryClick: () -> Unit) {
    entry<SettingsKey> { key ->
        SettingsScreen(
            viewModel = koinViewModel<SettingsViewModel>(parameters = { parametersOf(key.importUri) }),
            // A file to import goes to its tab; otherwise the screen picks the one left last.
            initialTab = if (key.importUri != null) SettingsTab.Backup else null,
            onBack = onBack,
            onStatsClick = onStatsClick,
            onSeparationClick = onSeparationClick,
            onQuizClick = onQuizClick,
            onQuizSettingsClick = onQuizSettingsClick,
            onLyricsSearchClick = onLyricsSearchClick,
            onRecognitionHistoryClick = onRecognitionHistoryClick,
        )
    }
}
