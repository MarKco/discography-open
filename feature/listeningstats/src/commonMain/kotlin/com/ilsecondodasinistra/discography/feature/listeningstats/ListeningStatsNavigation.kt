package com.ilsecondodasinistra.discography.feature.listeningstats

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.ilsecondodasinistra.discography.core.model.HistoryPeriod
import com.ilsecondodasinistra.discography.core.model.StorySpan
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object ListeningStatsKey : NavKey

fun EntryProviderScope<NavKey>.listeningStatsEntry(
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onKpiSettings: () -> Unit,
    onHistoryClick: (HistoryPeriod) -> Unit,
    onTrendClick: () -> Unit,
    onVinylStoryClick: (StorySpan) -> Unit,
) {
    entry<ListeningStatsKey> {
        ListeningStatsScreen(koinViewModel(), onBack, onRecordClick, onArtistClick, onSeparationClick, onKpiSettings, onHistoryClick, onTrendClick, onVinylStoryClick)
    }
}

/** "Andamento nel tempo": full screen, landscape. */
@Serializable
data object TrendKey : NavKey

fun EntryProviderScope<NavKey>.trendEntry(onBack: () -> Unit) {
    entry<TrendKey> { TrendScreen(koinViewModel(), onBack) }
}

/** "Il tuo anno in vinile" in screens; [span] = `StorySpan.encode()`. [slide] = open on that one and stay there (a link used to look at it); null = the story plays from the start. */
@Serializable
data class VinylStoryKey(val span: String, val slide: Int? = null) : NavKey

fun EntryProviderScope<NavKey>.vinylStoryEntry(onBack: () -> Unit) {
    entry<VinylStoryKey> { key ->
        VinylStoryScreen(koinViewModel<VinylStoryViewModel>(parameters = { parametersOf(key.span) }), key.slide, onBack)
    }
}

/** "Cronologia ascolti": [period] is the chip selected when it opens (see [HistoryPeriod.encode]). */
@Serializable
data class ListeningHistoryKey(val period: String = "all") : NavKey

fun EntryProviderScope<NavKey>.listeningHistoryEntry(onBack: () -> Unit, onRecordClick: (String) -> Unit) {
    entry<ListeningHistoryKey> { key ->
        ListeningHistoryScreen(
            koinViewModel<ListeningHistoryViewModel>(parameters = { parametersOf(key.period) }),
            onBack, onRecordClick,
        )
    }
}

/** "Riconoscimenti": what "Riconosci il disco" heard on this device. */
@Serializable
data object RecognitionHistoryKey : NavKey

fun EntryProviderScope<NavKey>.recognitionHistoryEntry(onBack: () -> Unit, onRecordClick: (String) -> Unit) {
    entry<RecognitionHistoryKey> { RecognitionHistoryScreen(koinViewModel(), onBack, onRecordClick) }
}

/** The statistics page as a tab of the home ([contentPadding]: room for the tab bar). */
@Composable
fun ListeningStatsTab(
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onKpiSettings: () -> Unit,
    onHistoryClick: (HistoryPeriod) -> Unit,
    onTrendClick: () -> Unit,
    onVinylStoryClick: (StorySpan) -> Unit,
    contentPadding: PaddingValues,
    /** The page sits under a row of tabs of its own that already clears the status bar. */
    embedded: Boolean = false,
    viewModel: ListeningStatsViewModel = koinViewModel(),
) {
    ListeningStatsScreen(
        viewModel = viewModel,
        onBack = null,
        onRecordClick = onRecordClick,
        onArtistClick = onArtistClick,
        onSeparationClick = onSeparationClick,
        onKpiSettings = onKpiSettings,
        onHistoryClick = onHistoryClick,
        onTrendClick = onTrendClick,
        onVinylStoryClick = onVinylStoryClick,
        tabBarPadding = contentPadding.calculateBottomPadding(),
        embedded = embedded,
    )
}
