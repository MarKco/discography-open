package com.ilsecondodasinistra.discography.feature.kpis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.model.ArtistKpi
import com.ilsecondodasinistra.discography.core.model.KpiId
import com.ilsecondodasinistra.discography.core.model.KpiLayout
import com.ilsecondodasinistra.discography.core.model.KpiScreen
import com.ilsecondodasinistra.discography.core.model.ListeningKpi
import com.ilsecondodasinistra.discography.core.model.OverviewKpi
import com.ilsecondodasinistra.discography.core.model.SpendingKpi
import com.ilsecondodasinistra.discography.core.model.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KpisViewModel constructor(
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    /** Null until the preferences are read, so the page doesn't flash the defaults. */
    val uiState: StateFlow<UserPreferences?> = preferences.preferences
        .map<UserPreferences, UserPreferences?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun <E> save(screen: KpiScreen, layout: KpiLayout<E>) where E : Enum<E>, E : KpiId {
        viewModelScope.launch { preferences.setKpiLayout(screen, layout.encode()) }
    }

    fun reset(screen: KpiScreen) {
        val encoded = when (screen) {
            KpiScreen.Spending -> KpiLayout.default(SpendingKpi.entries)
            KpiScreen.Overview -> KpiLayout.default(OverviewKpi.entries)
            KpiScreen.Listening -> KpiLayout.default(ListeningKpi.entries)
            KpiScreen.Artist -> KpiLayout.default(ArtistKpi.entries)
        }.encode()
        viewModelScope.launch { preferences.setKpiLayout(screen, encoded) }
    }
}
