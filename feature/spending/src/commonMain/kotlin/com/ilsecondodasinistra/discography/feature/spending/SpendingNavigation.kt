package com.ilsecondodasinistra.discography.feature.spending

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import org.koin.compose.viewmodel.koinViewModel

/** The "Schei" page as a tab of the home ([contentPadding]: room for the tab bar). */
@Composable
fun SpendingTab(
    onRecordClick: (String) -> Unit,
    onKpiSettings: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: SpendingViewModel = koinViewModel(),
    /** Shown inside the "Statistiche" page: no title and no status bar scrim of its own. */
    embedded: Boolean = false,
) {
    SpendingScreen(viewModel, onRecordClick, onKpiSettings, contentPadding.calculateBottomPadding(), embedded)
}
