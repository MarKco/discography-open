package com.ilsecondodasinistra.discography.navigation

import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_spending
import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_overview
import com.ilsecondodasinistra.discography.shared.app.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import com.ilsecondodasinistra.discography.core.ui.NowPlayingLogo
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.model.KpiScreen
import com.ilsecondodasinistra.discography.feature.overview.OverviewTab
import com.ilsecondodasinistra.discography.feature.spending.SpendingTab

/** In tab order: the first one is where the page opens. */
private enum class StatisticsPage { Overview, Spending }

/** "Statistiche" (setting "Mostra statistiche raggruppate"): Collezione and Schei as the two tabs of one page, Collezione first. */
@Composable
fun StatisticsTab(
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onKpiSettings: (KpiScreen) -> Unit,
    contentPadding: PaddingValues,
) {
    // Both pages, whatever the two single-tab switches say (they are disabled while the tabs are grouped).
    val pages = StatisticsPage.entries
    val states = rememberSaveableStateHolder()
    var selected by rememberSaveable { mutableStateOf(pages.first().name) }
    val page = pages.firstOrNull { it.name == selected } ?: pages.first()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
        PrimaryTabRow(
            selectedTabIndex = pages.indexOf(page),
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            pages.forEach { item ->
                Tab(
                    selected = item == page,
                    onClick = { selected = item.name },
                    text = {
                        Text(
                            stringResource(
                                when (item) {
                                    StatisticsPage.Overview -> Res.string.tab_overview
                                    StatisticsPage.Spending -> Res.string.tab_spending
                                },
                            ),
                        )
                    },
                )
            }
        }
            // The shortcut to what is playing sits next to the tabs (these pages have no title row).
            NowPlayingLogo(onOpen = onRecordClick, modifier = Modifier.padding(horizontal = 12.dp), hideWhenIdle = true)
        }
        Box(Modifier.weight(1f)) {
            // Each page keeps its own scroll position while the other one is shown.
            states.SaveableStateProvider(page.name) {
                when (page) {
                    StatisticsPage.Overview -> OverviewTab(onRecordClick, onArtistClick, onSeparationClick, { onKpiSettings(KpiScreen.Overview) }, contentPadding, embedded = true)
                    StatisticsPage.Spending -> SpendingTab(onRecordClick, { onKpiSettings(KpiScreen.Spending) }, contentPadding, embedded = true)
                }
            }
        }
    }
}
