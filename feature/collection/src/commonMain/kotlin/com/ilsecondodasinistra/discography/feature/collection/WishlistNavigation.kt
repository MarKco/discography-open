package com.ilsecondodasinistra.discography.feature.collection

import org.koin.compose.viewmodel.koinViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The Wish-listening list. */
@Serializable
data object WishlistKey : NavKey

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
