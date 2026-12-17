package com.ilsecondodasinistra.discography.feature.overview

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import org.koin.compose.viewmodel.koinViewModel

/** The "Collezione" page as a tab of the home ([contentPadding]: room for the tab bar). */
@Composable
fun OverviewTab(
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onKpiSettings: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: OverviewViewModel = koinViewModel(),
    /** Shown inside the "Statistiche" page: no title and no status bar scrim of its own. */
    embedded: Boolean = false,
) {
    OverviewScreen(viewModel, onRecordClick, onArtistClick, onSeparationClick, onKpiSettings, contentPadding.calculateBottomPadding(), embedded)
}
