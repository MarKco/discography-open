package com.ilsecondodasinistra.discography.feature.settings

import org.jetbrains.compose.resources.StringResource
import com.ilsecondodasinistra.discography.core.ui.rememberMessageShower
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_wishlist_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_wishlist
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_version
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_title
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_timing_hints_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_timing_hints
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_sync
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_order
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_listening
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_general
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_data
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_tab_backup
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_uptodate
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_folder_unavailable
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_failed
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_done_changes
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_done
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_stats_tab_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_stats_tab
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_paths_tab
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_paths_tab_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_stats_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_stats
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_spotify_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_spotify_autoplay_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_spotify_autoplay
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_recognition_history
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_recognition_history_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_song_recognition
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_song_recognition_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_spotify
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_spending_tab_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_spending_tab
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shops_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shops
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_translation_log
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_translation_log_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_share_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_share_chooser
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_share
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_separation_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_separation
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_spending
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_records_data
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_listening
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_info
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_home
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_curiosities
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_backup
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_restore_deleted_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_restore_deleted
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_records
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_quiz_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_quiz_settings_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lyrics_search
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lyrics_search_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_quiz_settings
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_quiz
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_overview_tab_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_overview_tab
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_now_playing_logo_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_now_playing_logo
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notification_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notification_countdown_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notification_countdown
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_flip_reminder
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_flip_reminder_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notification_blocked
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notification_allow
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notification
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_none
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_market_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_market_starting
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_market_running
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_market_never
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_market
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_live_badge_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_live_badge
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_listens
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_invalid_file
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_imported_records
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_imported_purchases
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_imported_none
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_imported
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_failed
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_images_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_images
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_hide_ripoffs_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_hide_ripoffs
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_group_stats_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_group_stats
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_exported
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_export_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_export_failed
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_export
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_detail_order
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_crate_haptics_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_crate_haptics
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_collection
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_birth_year_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_birth_year
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_backup_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_backup
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_back
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_artist_origin_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_artist_origin
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.Res
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.data.sync.SyncError
import com.ilsecondodasinistra.discography.core.data.sync.SyncResult
import com.ilsecondodasinistra.discography.core.model.HomeTab
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.format
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The pages of Settings, in the order of the tab bar. */
internal enum class SettingsTab(val title: StringResource) {
    General(Res.string.feature_settings_tab_general),
    Listening(Res.string.feature_settings_tab_listening),
    Sync(Res.string.feature_settings_tab_sync),
    Backup(Res.string.feature_settings_tab_backup),
    Data(Res.string.feature_settings_tab_data),
}

/** The tab left open last, kept while the app lives: Settings reopens where it was. */
private var lastSettingsTab = SettingsTab.General

internal val importDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)

@Composable
internal fun SettingsScreen(viewModel: SettingsViewModel, initialTab: SettingsTab?, onBack: () -> Unit, onStatsClick: () -> Unit, onSeparationClick: () -> Unit, onQuizClick: () -> Unit, onQuizSettingsClick: () -> Unit, onLyricsSearchClick: () -> Unit, onRecognitionHistoryClick: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hiddenTabs = buildSet {
        if (!state.statsTab && !state.pathsTab) add(HomeTab.Stats)
        // Grouped: Schei and Collezione live inside "Statistiche"; not grouped: "Statistiche" doesn't exist.
        if (!state.spendingTab || state.groupStats) add(HomeTab.Spending)
        if (!state.overviewTab || state.groupStats) add(HomeTab.Overview)
        if (!state.groupStats) add(HomeTab.Statistics)
    }
    // Opens on the tab asked for (a file to import) or on the one left last in this run of the app.
    val pagerState = rememberPagerState(initialPage = (initialTab ?: lastSettingsTab).ordinal) { SettingsTab.entries.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(pagerState.currentPage) { lastSettingsTab = SettingsTab.entries[pagerState.currentPage] }
    var showDeleted by rememberSaveable { mutableStateOf(false) }
    var showShops by rememberSaveable { mutableStateOf(false) }
    var showLastfmLog by rememberSaveable { mutableStateOf(false) }
    var showTranslationLog by rememberSaveable { mutableStateOf(false) }
    var showTabOrder by rememberSaveable { mutableStateOf(false) }
    var showDetailOrder by rememberSaveable { mutableStateOf(false) }
    var showBirthYear by rememberSaveable { mutableStateOf(false) }
    val pickExport = rememberBackupSavePicker(viewModel::exportTo)
    val pickImport = rememberBackupOpenPicker(viewModel::readImport)
    val shareTitle = stringResource(Res.string.feature_settings_share_chooser)
    val openNotificationSettings = viewModel::openNotificationSettings
    val showMessage = rememberMessageShower()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            val message = when (event) {
                is SettingsEvent.Synced -> when (val result = event.result) {
                    SyncResult.Disabled -> null
                    SyncResult.NoChange -> getString(Res.string.feature_settings_sync_uptodate)
                    is SyncResult.Ok ->
                        getString(if (result.changes > 0) Res.string.feature_settings_sync_done_changes else Res.string.feature_settings_sync_done)
                    is SyncResult.Failed -> getString(
                        if (result.error == SyncError.FolderUnavailable) Res.string.feature_settings_sync_folder_unavailable else Res.string.feature_settings_sync_failed,
                    )
                }
                SettingsEvent.Exported -> getString(Res.string.feature_settings_exported)
                SettingsEvent.ExportFailed -> getString(Res.string.feature_settings_export_failed)
                SettingsEvent.InvalidFile -> getString(Res.string.feature_settings_invalid_file)
                SettingsEvent.ImportFailed -> getString(Res.string.feature_settings_import_failed)
                is SettingsEvent.Imported -> listOfNotNull(
                    event.listens.takeIf { it > 0 }?.let { getPluralString(Res.plurals.feature_settings_imported, it, it) },
                    event.records.takeIf { it > 0 }?.let { getPluralString(Res.plurals.feature_settings_imported_records, it, it) },
                    event.purchases.takeIf { it > 0 }?.let { getPluralString(Res.plurals.feature_settings_imported_purchases, it, it) },
                ).joinToString(" · ").ifEmpty { getString(Res.string.feature_settings_imported_none) }
            }
            message?.let(showMessage)
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshPermission()
        onPauseOrDispose { }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 64.dp),
        ) {
            Text(
                stringResource(Res.string.feature_settings_title),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            PrimaryScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                edgePadding = 12.dp,
                containerColor = Color.Transparent,
                divider = {},
                modifier = Modifier.padding(top = 8.dp),
            ) {
                SettingsTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                        text = { Text(stringResource(tab.title)) },
                    )
                }
            }
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                    when (SettingsTab.entries[page]) {
                        SettingsTab.General -> {
                        Section(stringResource(Res.string.feature_settings_section_home)) {
                            SettingRow(
                                icon = Icons.Rounded.SwapVert,
                                title = stringResource(Res.string.feature_settings_tab_order),
                                summary = state.tabOrder.filter { it !in hiddenTabs }.map { stringResource(it.title) }.joinToString(" · "),
                                onClick = { showTabOrder = true },
                            )
                            SettingRow(
                                icon = Icons.Rounded.ViewAgenda,
                                title = stringResource(Res.string.feature_settings_detail_order),
                                summary = state.detailOrder.map { stringResource(it.title) }.joinToString(" · "),
                                onClick = { showDetailOrder = true },
                            )
                            SettingRow(
                                icon = Icons.Rounded.BarChart,
                                title = stringResource(Res.string.feature_settings_stats_tab),
                                summary = stringResource(Res.string.feature_settings_stats_tab_summary),
                                onClick = { viewModel.setStatsTab(!state.statsTab) },
                                trailing = { Switch(checked = state.statsTab, onCheckedChange = viewModel::setStatsTab) },
                            )
                            SettingRow(
                                icon = Icons.Rounded.Route,
                                title = stringResource(Res.string.feature_settings_paths_tab),
                                summary = stringResource(Res.string.feature_settings_paths_tab_summary),
                                onClick = { viewModel.setPathsTab(!state.pathsTab) },
                                trailing = { Switch(checked = state.pathsTab, onCheckedChange = viewModel::setPathsTab) },
                            )
                            SettingRow(
                                icon = Icons.Rounded.Paid,
                                title = stringResource(Res.string.feature_settings_spending_tab),
                                summary = stringResource(Res.string.feature_settings_spending_tab_summary),
                                onClick = { viewModel.setSpendingTab(!state.spendingTab) },
                                enabled = !state.groupStats,
                                trailing = { Switch(checked = state.spendingTab, onCheckedChange = viewModel::setSpendingTab, enabled = !state.groupStats) },
                            )
                            SettingRow(
                                icon = Icons.Rounded.PieChart,
                                title = stringResource(Res.string.feature_settings_overview_tab),
                                summary = stringResource(Res.string.feature_settings_overview_tab_summary),
                                onClick = { viewModel.setOverviewTab(!state.overviewTab) },
                                enabled = !state.groupStats,
                                trailing = { Switch(checked = state.overviewTab, onCheckedChange = viewModel::setOverviewTab, enabled = !state.groupStats) },
                            )
                            SettingRow(
                                icon = Icons.Rounded.Insights,
                                title = stringResource(Res.string.feature_settings_group_stats),
                                summary = stringResource(Res.string.feature_settings_group_stats_summary),
                                onClick = { viewModel.setGroupStats(!state.groupStats) },
                                trailing = { Switch(checked = state.groupStats, onCheckedChange = viewModel::setGroupStats) },
                            )
                            SettingRow(
                                icon = Icons.Rounded.Vibration,
                                title = stringResource(Res.string.feature_settings_crate_haptics),
                                summary = stringResource(Res.string.feature_settings_crate_haptics_summary),
                                onClick = { viewModel.setCrateHaptics(!state.crateHaptics) },
                                trailing = { Switch(checked = state.crateHaptics, onCheckedChange = viewModel::setCrateHaptics) },
                            )
                            SettingRow(
                                icon = Icons.Rounded.Mic,
                                title = stringResource(Res.string.feature_settings_live_badge),
                                summary = stringResource(Res.string.feature_settings_live_badge_summary),
                                onClick = { viewModel.setLiveBadge(!state.liveBadge) },
                                trailing = { Switch(checked = state.liveBadge, onCheckedChange = viewModel::setLiveBadge) },
                            )
                        }
                        Section(stringResource(Res.string.feature_settings_section_info)) {
                            InfoRow(stringResource(Res.string.feature_settings_version), state.appVersion.orEmpty())
                            InfoRow(stringResource(Res.string.feature_settings_collection), stringResource(Res.string.feature_settings_records, state.recordCount))
                            InfoRow(stringResource(Res.string.feature_settings_listens), listensText(state.listenTotal))
                        }
                        }
                        SettingsTab.Listening -> {
                        Section(stringResource(Res.string.feature_settings_section_listening)) {
                            SettingRow(
                                icon = Icons.Rounded.Insights,
                                title = stringResource(Res.string.feature_settings_stats),
                                summary = stringResource(Res.string.feature_settings_stats_summary),
                                onClick = onStatsClick,
                            )
                            SettingRow(
                                icon = Icons.Rounded.Cake,
                                title = stringResource(Res.string.feature_settings_birth_year),
                                summary = stringResource(Res.string.feature_settings_birth_year_summary, state.birthYear),
                                onClick = { showBirthYear = true },
                            )
                            SettingRow(
                                icon = Icons.Rounded.Schedule,
                                title = stringResource(Res.string.feature_settings_timing_hints),
                                summary = stringResource(Res.string.feature_settings_timing_hints_summary),
                                onClick = { viewModel.setTimingHints(!state.timingHints) },
                                trailing = { Switch(checked = state.timingHints, onCheckedChange = viewModel::setTimingHints) },
                            )
                            SettingRow(
                                icon = Icons.Rounded.Bookmarks,
                                title = stringResource(Res.string.feature_settings_wishlist),
                                summary = stringResource(Res.string.feature_settings_wishlist_summary),
                                onClick = { viewModel.setWishlistEnabled(!state.wishlistEnabled) },
                                trailing = { Switch(checked = state.wishlistEnabled, onCheckedChange = viewModel::setWishlistEnabled) },
                            )
                            if (state.hasNotifications) {
                            SettingRow(
                                icon = Icons.Rounded.Notifications,
                                title = stringResource(Res.string.feature_settings_notification),
                                summary = stringResource(Res.string.feature_settings_notification_summary),
                                onClick = { viewModel.setNotification(!state.notificationEnabled) },
                                trailing = {
                                    Switch(checked = state.notificationEnabled, onCheckedChange = viewModel::setNotification)
                                },
                            )
                            NotificationBlockedRow(visible = state.notificationEnabled && !state.canNotify, onClick = openNotificationSettings)
                            SettingRow(
                                icon = Icons.Rounded.Timer,
                                title = stringResource(Res.string.feature_settings_notification_countdown),
                                summary = stringResource(Res.string.feature_settings_notification_countdown_summary),
                                onClick = { viewModel.setNotificationCountdown(!state.notificationCountdown) },
                                enabled = state.notificationEnabled,
                                trailing = {
                                    Switch(
                                        checked = state.notificationCountdown,
                                        onCheckedChange = viewModel::setNotificationCountdown,
                                        enabled = state.notificationEnabled,
                                    )
                                },
                            )
                            SettingRow(
                                icon = Icons.Rounded.FlipCameraAndroid,
                                title = stringResource(Res.string.feature_settings_flip_reminder),
                                summary = stringResource(Res.string.feature_settings_flip_reminder_summary),
                                onClick = { viewModel.setFlipReminder(!state.flipReminder) },
                                trailing = { Switch(checked = state.flipReminder, onCheckedChange = viewModel::setFlipReminder) },
                            )
                            }
                            SettingRow(
                                icon = Icons.Rounded.Album,
                                title = stringResource(Res.string.feature_settings_now_playing_logo),
                                summary = stringResource(Res.string.feature_settings_now_playing_logo_summary),
                                onClick = { viewModel.setNowPlayingLogo(!state.nowPlayingLogo) },
                                trailing = { Switch(checked = state.nowPlayingLogo, onCheckedChange = viewModel::setNowPlayingLogo) },
                            )
                            SettingRow(
                                icon = Icons.Rounded.Mic,
                                title = stringResource(Res.string.feature_settings_song_recognition),
                                summary = stringResource(Res.string.feature_settings_song_recognition_summary),
                                onClick = { viewModel.setSongRecognition(!state.songRecognition) },
                                trailing = { Switch(checked = state.songRecognition, onCheckedChange = viewModel::setSongRecognition) },
                            )
                            SettingRow(
                                icon = Icons.Rounded.OpenInNew,
                                title = stringResource(Res.string.feature_settings_spotify),
                                summary = stringResource(Res.string.feature_settings_spotify_summary),
                                onClick = { viewModel.setSpotifyButton(!state.spotifyButton) },
                                trailing = {
                                    Switch(checked = state.spotifyButton, onCheckedChange = viewModel::setSpotifyButton)
                                },
                            )
                            SettingRow(
                                icon = Icons.Rounded.PlayCircle,
                                title = stringResource(Res.string.feature_settings_spotify_autoplay),
                                summary = stringResource(Res.string.feature_settings_spotify_autoplay_summary),
                                onClick = { viewModel.setSpotifyAutoPlay(!state.spotifyAutoPlay) },
                                enabled = state.spotifyButton,
                                trailing = {
                                    Switch(
                                        checked = state.spotifyAutoPlay,
                                        onCheckedChange = viewModel::setSpotifyAutoPlay,
                                        enabled = state.spotifyButton,
                                    )
                                },
                            )
                        }
                        Section(stringResource(Res.string.feature_settings_section_spending)) {
                            SettingRow(
                                icon = Icons.Rounded.VisibilityOff,
                                title = stringResource(Res.string.feature_settings_hide_ripoffs),
                                summary = stringResource(Res.string.feature_settings_hide_ripoffs_summary),
                                onClick = { viewModel.setHideRipOffs(!state.hideRipOffs) },
                                trailing = { Switch(checked = state.hideRipOffs, onCheckedChange = viewModel::setHideRipOffs) },
                            )
                        }
                        Section(stringResource(Res.string.feature_settings_section_curiosities)) {
                            SettingRow(
                                icon = Icons.Rounded.Hub,
                                title = stringResource(Res.string.feature_settings_separation),
                                summary = stringResource(Res.string.feature_settings_separation_summary),
                                onClick = onSeparationClick,
                            )
                            SettingRow(
                                icon = Icons.Rounded.Mic,
                                title = stringResource(Res.string.feature_settings_recognition_history),
                                summary = stringResource(Res.string.feature_settings_recognition_history_summary),
                                onClick = onRecognitionHistoryClick,
                            )
                            SettingRow(
                                icon = Icons.Rounded.Lyrics,
                                title = stringResource(Res.string.feature_settings_lyrics_search),
                                summary = stringResource(Res.string.feature_settings_lyrics_search_summary),
                                onClick = onLyricsSearchClick,
                            )
                            SettingRow(
                                icon = Icons.Rounded.Quiz,
                                title = stringResource(Res.string.feature_settings_quiz),
                                summary = stringResource(Res.string.feature_settings_quiz_summary),
                                onClick = onQuizClick,
                            )
                            SettingRow(
                                icon = Icons.Rounded.Tune,
                                title = stringResource(Res.string.feature_settings_quiz_settings),
                                summary = stringResource(Res.string.feature_settings_quiz_settings_summary),
                                onClick = onQuizSettingsClick,
                            )
                        }
                        LastfmSection(state.lastfm, onSetEnabled = viewModel::setLastfmEnabled, onSetUser = viewModel::setLastfmUser, onUpdate = viewModel::updateLastfm, onClear = viewModel::clearLastfm, onShowLog = { showLastfmLog = true })
                        MoodsSection(state.lastfm.moods, onUpdate = viewModel::updateMoods, onClear = viewModel::clearMoods)
                        }
                        SettingsTab.Sync -> {
                        SyncSection(state, viewModel, onNotificationSettings = openNotificationSettings)
                        }
                        SettingsTab.Backup -> {
                        Section(stringResource(Res.string.feature_settings_section_backup)) {
                            SettingRow(
                                icon = Icons.Rounded.FileDownload,
                                title = stringResource(Res.string.feature_settings_export),
                                summary = stringResource(Res.string.feature_settings_export_summary),
                                onClick = { pickExport(viewModel.exportFileName()) },
                            )
                            if (state.canShareBackup) {
                                SettingRow(
                                    icon = Icons.Rounded.Share,
                                    title = stringResource(Res.string.feature_settings_share),
                                    summary = stringResource(Res.string.feature_settings_share_summary),
                                    onClick = { viewModel.share(shareTitle) },
                                )
                            }
                            SettingRow(
                                icon = Icons.Rounded.FileUpload,
                                title = stringResource(Res.string.feature_settings_import),
                                summary = stringResource(Res.string.feature_settings_import_summary),
                                onClick = pickImport,
                            )
                            SettingRow(
                                icon = Icons.Rounded.Backup,
                                title = stringResource(Res.string.feature_settings_backup),
                                summary = stringResource(Res.string.feature_settings_backup_summary),
                            )
                        }
                        }
                        SettingsTab.Data -> {
                        Section(stringResource(Res.string.feature_settings_section_records_data)) {
                            if (state.pendingImages > 0) {
                                SettingRow(
                                    icon = Icons.Rounded.CloudDownload,
                                    title = stringResource(Res.string.feature_settings_images),
                                    summary = pluralStringResource(Res.plurals.feature_settings_images_summary, state.pendingImages, state.pendingImages),
                                    onClick = viewModel::downloadImages,
                                )
                            }
                            if (state.artistsToLookUp > 0) {
                                SettingRow(
                                    icon = Icons.Rounded.Public,
                                    title = stringResource(Res.string.feature_settings_artist_origin),
                                    summary = pluralStringResource(Res.plurals.feature_settings_artist_origin_summary, state.artistsToLookUp, state.artistsToLookUp),
                                    onClick = viewModel::lookUpArtists,
                                )
                            }
                            if (state.deleted.isNotEmpty()) {
                                SettingRow(
                                    icon = Icons.Rounded.Restore,
                                    title = stringResource(Res.string.feature_settings_restore_deleted),
                                    summary = pluralStringResource(Res.plurals.feature_settings_restore_deleted_summary, state.deleted.size, state.deleted.size),
                                    onClick = { showDeleted = true },
                                )
                            }
                            if (state.market.available) {
                                val market = state.market
                                SettingRow(
                                    icon = Icons.Rounded.Sell,
                                    title = stringResource(Res.string.feature_settings_market),
                                    summary = when {
                                        market.refresh.running && market.refresh.total > 0 ->
                                            stringResource(Res.string.feature_settings_market_running, market.refresh.done, market.refresh.total)
                                        market.refresh.running -> stringResource(Res.string.feature_settings_market_starting)
                                        market.lastUpdate != null -> stringResource(
                                            Res.string.feature_settings_market_summary, PartialDate.of(market.lastUpdate).format(), market.withValue,
                                        )
                                        else -> stringResource(Res.string.feature_settings_market_never)
                                    },
                                    onClick = { if (!market.refresh.running || market.refresh.total == 0) viewModel.refreshMarket() },
                                )
                            }
                            SettingRow(
                                icon = Icons.Rounded.Storefront,
                                title = stringResource(Res.string.feature_settings_shops),
                                summary = pluralStringResource(Res.plurals.feature_settings_shops_summary, state.shops.size, state.shops.size),
                                onClick = { showShops = true },
                            )
                            SettingRow(
                                icon = Icons.Rounded.Translate,
                                title = stringResource(Res.string.feature_settings_translation_log),
                                summary = stringResource(Res.string.feature_settings_translation_log_summary),
                                onClick = { showTranslationLog = true },
                            )
                        }
                        }
                    }
                }
            }
        }
        StatusBarScrim()
        FilledTonalIconButton(
            onClick = onBack,
            modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_settings_back))
        }
    }

    if (showBirthYear) {
        BirthYearDialog(
            year = state.birthYear,
            onConfirm = { viewModel.setBirthYear(it); showBirthYear = false },
            onDismiss = { showBirthYear = false },
        )
    }

    if (showDetailOrder) {
        DetailOrderSheet(
            order = state.detailOrder,
            onChange = viewModel::setDetailOrder,
            onDismiss = { showDetailOrder = false },
        )
    }

    if (showTabOrder) {
        TabOrderSheet(
            order = state.tabOrder,
            hidden = hiddenTabs,
            onChange = viewModel::setTabOrder,
            onDismiss = { showTabOrder = false },
        )
    }

    if (showTranslationLog) {
        val log by viewModel.translationLogEntries.collectAsStateWithLifecycle()
        TranslationLogSheet(entries = log, onClear = viewModel::clearTranslationLog, onShare = { title, text -> viewModel.shareText(title, text) }, onDismiss = { showTranslationLog = false })
    }
    if (showLastfmLog) {
        val log by viewModel.lastfmLog.collectAsStateWithLifecycle()
        LastfmLogSheet(entries = log, onClear = viewModel::clearLastfmLog, onShare = { title, text -> viewModel.shareText(title, text) }, onDismiss = { showLastfmLog = false })
    }
    if (showShops) {
        ShopsSheet(
            shops = state.shops,
            onRename = viewModel::renameShop,
            onCreate = viewModel::createShop,
            onDelete = viewModel::deleteShop,
            onDismiss = { showShops = false },
        )
    }

    if (showDeleted && state.deleted.isNotEmpty()) {
        RestoreDeletedDialog(
            records = state.deleted,
            onRestore = { keys ->
                showDeleted = false
                viewModel.restoreDeleted(keys)
            },
            onDismiss = { showDeleted = false },
        )
    }

    state.importPreview?.let { preview ->
        ImportDialog(
            preview = preview,
            onMerge = { viewModel.confirmImport(replace = false) },
            onReplace = { viewModel.confirmImport(replace = true) },
            onDismiss = viewModel::cancelImport,
        )
    }
}

@Composable
internal fun listensText(total: Float): String =
    if (total == 0f) stringResource(Res.string.feature_settings_none) else listenCountText(total)

@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title.uppercase(),
        style = OverlineStyle,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 8.dp),
    )
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
    ) {
        Column(Modifier.padding(vertical = 8.dp), content = content)
    }
}

@Composable
internal fun SettingRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.38f)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

/** "Le notifiche di Discography sono disattivate nel sistema" with the button to the system settings (only when [visible]). */
@Composable
internal fun NotificationBlockedRow(visible: Boolean, onClick: () -> Unit) {
    if (!visible) return
    Row(
        Modifier.fillMaxWidth().padding(start = 56.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.feature_settings_notification_blocked),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onClick) { Text(stringResource(Res.string.feature_settings_notification_allow)) }
    }
}
