package com.ilsecondodasinistra.discography.feature.separation

import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Gradi di separazione": two people of the credits and the chain of records that links them; [from] = person already chosen as the first one. */
@Serializable
data class SeparationKey(val from: Long = NO_PERSON) : NavKey

const val NO_PERSON = -1L

fun EntryProviderScope<NavKey>.separationEntry(onBack: () -> Unit, onRecordClick: (String) -> Unit, onArtistClick: (Long) -> Unit) {
    entry<SeparationKey> { key ->
        SeparationScreen(
            koinViewModel<SeparationViewModel>(parameters = { parametersOf(key.from) }),
            onBack, onRecordClick, onArtistClick,
        )
    }
}
