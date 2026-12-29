package com.ilsecondodasinistra.discography.feature.collection

import org.koin.compose.viewmodel.koinViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.koin.core.parameter.parametersOf

/** The Wish-listening list. */
@Serializable
data object WishlistKey : NavKey

/** The wall of covers: the records with these [keys] (what the list was filtered on), empty = the whole collection. */
@Serializable
data class WallKey(val keys: List<String> = emptyList()) : NavKey

fun EntryProviderScope<NavKey>.wallEntry(onBack: () -> Unit, onRecordClick: (String) -> Unit) {
    entry<WallKey> { key -> WallScreen(koinViewModel<WallViewModel>(parameters = { parametersOf(key.keys) }), onBack, onRecordClick) }
}

fun EntryProviderScope<NavKey>.wishlistEntry(
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
) {
    entry<WishlistKey> {
        WishlistScreen(
            viewModel = koinViewModel(),
            onBack = onBack,
            onRecordClick = onRecordClick,
            onArtistClick = onArtistClick,
        )
    }
}
