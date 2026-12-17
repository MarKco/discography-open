package com.ilsecondodasinistra.discography.feature.kpis

import org.koin.compose.viewmodel.koinViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.ilsecondodasinistra.discography.core.model.KpiScreen
import kotlinx.serialization.Serializable

/** The page where the summary tiles of every screen are chosen and ordered, opened on the section of [screen]. */
@Serializable
data class KpisKey(val screen: KpiScreen) : NavKey

fun EntryProviderScope<NavKey>.kpisEntry(onBack: () -> Unit) {
    entry<KpisKey> { key -> KpisScreen(koinViewModel(), key.screen, onBack) }
}
