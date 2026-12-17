package com.ilsecondodasinistra.discography.feature.addrelease

import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** [sharedText]: a Discogs link received from the share sheet, searched right away. */
@Serializable
data class AddReleaseKey(val sharedText: String? = null) : NavKey

fun EntryProviderScope<NavKey>.addReleaseEntry(onBack: () -> Unit, onAdded: (recordKey: String) -> Unit) {
    entry<AddReleaseKey> { key ->
        AddReleaseScreen(
            viewModel = koinViewModel<AddReleaseViewModel>(parameters = { parametersOf(key.sharedText) }),
            onBack = onBack,
            onAdded = onAdded,
        )
    }
}
