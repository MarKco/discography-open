package com.ilsecondodasinistra.discography.feature.artist

import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data class ArtistKey(val artistId: Long) : NavKey

fun EntryProviderScope<NavKey>.artistEntry(onBack: () -> Unit, onRecordClick: (String) -> Unit, onArtistClick: (Long) -> Unit, onKpiSettings: () -> Unit, onSeparationClick: (Long) -> Unit) {
    entry<ArtistKey> { key ->
        ArtistScreen(
            viewModel = koinViewModel<ArtistViewModel>(parameters = { parametersOf(key.artistId) }),
            onBack = onBack,
            onRecordClick = onRecordClick,
            onArtistClick = onArtistClick,
            onKpiSettings = onKpiSettings,
            onSeparationClick = onSeparationClick,
        )
    }
}
