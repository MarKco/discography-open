package com.ilsecondodasinistra.discography.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.ui.NowPlayingLogo
import com.ilsecondodasinistra.discography.feature.listeningstats.ListeningStatsTab
import com.ilsecondodasinistra.discography.feature.paths.PathsTab
import com.ilsecondodasinistra.discography.core.model.HistoryPeriod
import com.ilsecondodasinistra.discography.core.model.StorySpan
import com.ilsecondodasinistra.discography.shared.app.generated.resources.Res
import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_paths
import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_stats
import org.jetbrains.compose.resources.stringResource

private enum class ListeningPage { Stats, Paths }

/**
 * The "Ascolti" tab: the listening statistics and, when "Percorsi" is on, the listening paths as its second page. With only one of the two on,
 * that page is shown alone, without the row of tabs.
 */
@Composable
fun ListeningHomeTab(
    statsOn: Boolean,
    pathsOn: Boolean,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onKpiSettings: () -> Unit,
    onHistoryClick: (HistoryPeriod) -> Unit,
    onTrendClick: () -> Unit,
    onVinylStoryClick: (StorySpan) -> Unit,
    onPathOpen: (resume: Long, genre: String) -> Unit,
    contentPadding: PaddingValues,
) {
    val pages = listOfNotNull(ListeningPage.Stats.takeIf { statsOn }, ListeningPage.Paths.takeIf { pathsOn })
    val states = rememberSaveableStateHolder()
    var selected by rememberSaveable { mutableStateOf(pages.first().name) }
    val page = pages.firstOrNull { it.name == selected } ?: pages.first()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (pages.size > 1) {
            Row(Modifier.statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                PrimaryTabRow(selectedTabIndex = pages.indexOf(page), modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.background) {
                    pages.forEach { item ->
                        Tab(
                            selected = item == page,
                            onClick = { selected = item.name },
                            text = { Text(stringResource(if (item == ListeningPage.Stats) Res.string.tab_stats else Res.string.tab_paths)) },
                        )
                    }
                }
                if (page == ListeningPage.Paths) NowPlayingLogo(onOpen = onRecordClick, modifier = Modifier.padding(horizontal = 12.dp), hideWhenIdle = true)
            }
        }
        Box(Modifier.weight(1f)) {
            states.SaveableStateProvider(page.name) {
                when (page) {
                    ListeningPage.Stats -> ListeningStatsTab(
                        onRecordClick = onRecordClick,
                        onArtistClick = onArtistClick,
                        onSeparationClick = onSeparationClick,
                        onKpiSettings = onKpiSettings,
                        onHistoryClick = onHistoryClick,
                        onTrendClick = onTrendClick,
                        onVinylStoryClick = onVinylStoryClick,
                        contentPadding = contentPadding,
                        embedded = pages.size > 1,
                    )
                    ListeningPage.Paths -> Box(Modifier.then(if (pages.size > 1) Modifier else Modifier.statusBarsPadding())) {
                        PathsTab(onOpen = onPathOpen, contentPadding = contentPadding)
                    }
                }
            }
        }
    }
}
