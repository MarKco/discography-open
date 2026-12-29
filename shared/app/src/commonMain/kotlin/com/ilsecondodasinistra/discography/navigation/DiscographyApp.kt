package com.ilsecondodasinistra.discography.navigation

import kotlinx.coroutines.flow.SharedFlow
import com.ilsecondodasinistra.discography.feature.settings.settingsEntry
import com.ilsecondodasinistra.discography.feature.settings.SettingsKey
import kotlinx.serialization.modules.subclass
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import androidx.savedstate.serialization.SavedStateConfiguration
import androidx.navigation3.runtime.EntryProviderScope
import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_stats
import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_statistics
import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_spending
import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_random
import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_overview
import com.ilsecondodasinistra.discography.shared.app.generated.resources.tab_collection
import com.ilsecondodasinistra.discography.shared.app.generated.resources.Res
import com.ilsecondodasinistra.discography.core.model.DeepLinkTarget
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.ilsecondodasinistra.discography.NowPlayingViewModel
import com.ilsecondodasinistra.discography.PurchasesViewModel
import com.ilsecondodasinistra.discography.LiveViewModel
import com.ilsecondodasinistra.discography.WishlistViewModel
import com.ilsecondodasinistra.discography.core.designsystem.component.LocalHazeState
import com.ilsecondodasinistra.discography.core.designsystem.component.glass
import com.ilsecondodasinistra.discography.core.model.HomeTab
import com.ilsecondodasinistra.discography.core.model.StorySpan
import com.ilsecondodasinistra.discography.core.model.KpiScreen
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.LocalPurchaseActions
import com.ilsecondodasinistra.discography.core.ui.LocalLive
import com.ilsecondodasinistra.discography.core.ui.LocalWishlist
import com.ilsecondodasinistra.discography.core.ui.BackGesture
import com.ilsecondodasinistra.discography.core.ui.LocalSharedTransitionScope
import com.ilsecondodasinistra.discography.feature.addrelease.AddReleaseKey
import com.ilsecondodasinistra.discography.feature.addrelease.addReleaseEntry
import com.ilsecondodasinistra.discography.CreditLookupViewModel
import com.ilsecondodasinistra.discography.core.ui.LocalCreditLookup
import com.ilsecondodasinistra.discography.feature.artist.ArtistKey
import com.ilsecondodasinistra.discography.feature.artist.artistEntry
import com.ilsecondodasinistra.discography.feature.collection.CollectionScreen
import com.ilsecondodasinistra.discography.feature.collection.WallKey
import com.ilsecondodasinistra.discography.feature.collection.wallEntry
import com.ilsecondodasinistra.discography.feature.collection.WishlistKey
import com.ilsecondodasinistra.discography.feature.collection.wishlistEntry
import com.ilsecondodasinistra.discography.feature.detail.DetailKey
import com.ilsecondodasinistra.discography.feature.detail.GalleryKey
import com.ilsecondodasinistra.discography.feature.detail.detailEntries
import com.ilsecondodasinistra.discography.feature.detail.lyricsSearchEntry
import com.ilsecondodasinistra.discography.core.model.HistoryPeriod
import com.ilsecondodasinistra.discography.feature.listeningstats.ListeningHistoryKey
import com.ilsecondodasinistra.discography.feature.listeningstats.recognitionHistoryEntry
import com.ilsecondodasinistra.discography.feature.listeningstats.ListeningStatsKey
import com.ilsecondodasinistra.discography.feature.listeningstats.ListeningStatsTab
import com.ilsecondodasinistra.discography.feature.overview.OverviewTab
import com.ilsecondodasinistra.discography.feature.spending.SpendingTab
import com.ilsecondodasinistra.discography.feature.listeningstats.TrendKey
import com.ilsecondodasinistra.discography.feature.listeningstats.VinylStoryKey
import com.ilsecondodasinistra.discography.feature.listeningstats.vinylStoryEntry
import com.ilsecondodasinistra.discography.feature.listeningstats.listeningHistoryEntry
import com.ilsecondodasinistra.discography.feature.listeningstats.trendEntry
import com.ilsecondodasinistra.discography.feature.listeningstats.listeningStatsEntry
import com.ilsecondodasinistra.discography.feature.random.RandomScreen
import com.ilsecondodasinistra.discography.feature.kpis.KpisKey
import com.ilsecondodasinistra.discography.feature.kpis.kpisEntry
import com.ilsecondodasinistra.discography.feature.quiz.QuizHistoryKey
import com.ilsecondodasinistra.discography.feature.quiz.QuizSettingsKey
import com.ilsecondodasinistra.discography.feature.quiz.QuizKey
import com.ilsecondodasinistra.discography.feature.quiz.quizEntries
import com.ilsecondodasinistra.discography.feature.paths.PathKey
import com.ilsecondodasinistra.discography.feature.paths.RadarKey
import kotlinx.coroutines.flow.first
import com.ilsecondodasinistra.discography.feature.paths.pathEntry
import com.ilsecondodasinistra.discography.feature.paths.radarEntry
import com.ilsecondodasinistra.discography.feature.separation.SeparationKey
import com.ilsecondodasinistra.discography.feature.separation.separationEntry
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Serializable
data object HomeKey : NavKey


@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun DiscographyApp(
    deepLink: StateFlow<DeepLinkTarget?>,
    onDeepLinkHandled: () -> Unit,
    importRequest: StateFlow<String?>,
    onImportHandled: () -> Unit,
    addRequest: StateFlow<String?>,
    onAddHandled: () -> Unit,
    /** Back requests that don't come from the system (the desktop's Escape key); each one pops the top screen, never the Home. */
    backRequests: SharedFlow<Unit>? = null,
) {
    // Non-Android platforms can't find the NavKey serializers by reflection: every key the back stack can hold is registered here.
    val backStack = rememberNavBackStack(remember { navConfiguration() }, HomeKey)
    LaunchedEffect(backRequests) {
        backRequests?.collect { if (backStack.size > 1) backStack.removeLastOrNull() }
    }
    // A launcher shortcut asks for a home tab: Home shows it and clears the request.
    var requestedTab by remember { mutableStateOf<HomeTab?>(null) }
    // A genre or style chip asked to filter the list on it.
    var requestedGenre by remember { mutableStateOf<String?>(null) }
    // A shortcut or the widget asked to recognise the record: the host starts listening (and asks for the microphone first when needed).
    var recognizeRequested by remember { mutableStateOf(false) }
    val pendingDeepLink by deepLink.collectAsStateWithLifecycle()
    LaunchedEffect(pendingDeepLink) {
        val target = pendingDeepLink ?: return@LaunchedEffect
        // A widget tap always lands on Home + the requested page.
        backStack.retainAll { it == HomeKey }
        when (target) {
            is DeepLinkTarget.Record -> backStack.add(DetailKey(target.key))
            is DeepLinkTarget.Artist -> backStack.add(ArtistKey(target.id))
            is DeepLinkTarget.Lyrics -> { backStack.add(DetailKey(target.key)); backStack.add(com.ilsecondodasinistra.discography.feature.detail.LyricsKey(target.key, target.position)) }
            DeepLinkTarget.Home -> Unit
            is DeepLinkTarget.Timeline -> backStack.add(TimelineKey(target.kind))
            DeepLinkTarget.Stats -> backStack.add(ListeningStatsKey)
            DeepLinkTarget.Trend -> backStack.add(TrendKey)
            is DeepLinkTarget.Path -> backStack.add(PathKey(startRelease = target.release, showFilters = true))
            is DeepLinkTarget.Radar -> backStack.add(RadarKey(target.release))
            is DeepLinkTarget.VinylStory -> backStack.add(VinylStoryKey(target.span.encode(), target.slide))
            DeepLinkTarget.Wall -> backStack.add(WallKey())
            DeepLinkTarget.Settings -> backStack.add(SettingsKey())
            is DeepLinkTarget.Tab -> requestedTab = target.tab
            is DeepLinkTarget.Quiz -> backStack.add(QuizKey(autoStart = target.start))
            DeepLinkTarget.Recognize -> recognizeRequested = true
        }
        onDeepLinkHandled()
    }
    val pendingImport by importRequest.collectAsStateWithLifecycle()
    LaunchedEffect(pendingImport) {
        val uri = pendingImport ?: return@LaunchedEffect
        // A .discography file opened from outside: Settings with the import dialog.
        backStack.retainAll { it == HomeKey }
        backStack.add(SettingsKey(importUri = uri))
        onImportHandled()
    }
    val pendingAdd by addRequest.collectAsStateWithLifecycle()
    LaunchedEffect(pendingAdd) {
        val text = pendingAdd ?: return@LaunchedEffect
        // A link shared from the browser or the Discogs app: the add screen searches it right away.
        backStack.retainAll { it == HomeKey }
        backStack.add(AddReleaseKey(sharedText = text))
        onAddHandled()
    }
    val onBack: () -> Unit = { if (backStack.size > 1) backStack.removeLastOrNull() }
    val openUrl = com.ilsecondodasinistra.discography.core.ui.rememberUrlOpener()
    // An album only streamed (Last.fm) has no record to open: its search page on Last.fm opens instead.
    val openRecord: (String) -> Unit = { key ->
        if (com.ilsecondodasinistra.discography.core.model.LastfmFusion.isStreamKey(key)) {
            val name = key.removePrefix(com.ilsecondodasinistra.discography.core.model.LastfmFusion.KEY_PREFIX).removePrefix("a:").replace('|', ' ')
            openUrl("https://www.last.fm/search/albums?q=" + java.net.URLEncoder.encode(name, "UTF-8"))
        } else backStack.add(DetailKey(key))
    }
    val openArtist: (Long) -> Unit = { backStack.add(ArtistKey(it)) }
    val openSeparation: (Long) -> Unit = { backStack.add(SeparationKey(from = it)) }
    val openImage: (String, Int) -> Unit = { key, index -> backStack.add(GalleryKey(key, index)) }

    val nowPlaying by koinViewModel<NowPlayingViewModel>().ui.collectAsStateWithLifecycle()
    val purchases = koinViewModel<PurchasesViewModel>()
    val wishlist by koinViewModel<WishlistViewModel>().ui.collectAsStateWithLifecycle()
    val live by koinViewModel<LiveViewModel>().ui.collectAsStateWithLifecycle()
    val moods by koinViewModel<com.ilsecondodasinistra.discography.MoodViewModel>().ui.collectAsStateWithLifecycle()
    val recognition by koinViewModel<com.ilsecondodasinistra.discography.RecognitionViewModel>().ui.collectAsStateWithLifecycle()
    val creditLookup = koinViewModel<CreditLookupViewModel>()
    val lyricsRepository = org.koin.compose.koinInject<com.ilsecondodasinistra.discography.core.data.LyricsRepository>()
    val notesRepository = org.koin.compose.koinInject<com.ilsecondodasinistra.discography.core.data.NotesRepository>()
    val translationRepository = org.koin.compose.koinInject<com.ilsecondodasinistra.discography.core.data.TranslationRepository>()
    val lyricsLinks = remember(lyricsRepository, notesRepository, translationRepository) {
        object : com.ilsecondodasinistra.discography.core.ui.LyricsLinks {
            override suspend fun info(releaseId: Long): Map<String, com.ilsecondodasinistra.discography.core.ui.TrackLyricsInfo> {
                val lyrics = lyricsRepository.of(releaseId).filterValues { !it.instrumental && !it.isEmpty }
                val notes = notesRepository.of(releaseId).filterValues { it.isNotEmpty() }
                val translations = translationRepository.of(releaseId).filterValues { it.isNotEmpty() }
                return (lyrics.keys + notes.keys + translations.keys).associateWith { p ->
                    com.ilsecondodasinistra.discography.core.ui.TrackLyricsInfo(text = p in lyrics, synced = lyrics[p]?.synced == true, notes = p in notes, translated = p in translations)
                }
            }

            override fun open(recordKey: String, position: String?) {
                backStack.add(com.ilsecondodasinistra.discography.feature.detail.LyricsKey(recordKey, position))
            }
        }
    }

    // The radar of a record: the detail's small card works it out here (the detail can't know the paths feature) and opens the full screen.
    val radarPaths = org.koin.compose.koinInject<com.ilsecondodasinistra.discography.core.data.paths.PathService>()
    val radarCollection = org.koin.compose.koinInject<com.ilsecondodasinistra.discography.core.data.CollectionRepository>()
    val radarLinks = remember {
        com.ilsecondodasinistra.discography.core.ui.RadarLinks(
            load = { release ->
                val radar = radarPaths.engine().radar(release, com.ilsecondodasinistra.discography.core.model.PathFilter(), System.currentTimeMillis())
                val wanted = radar.ships.mapTo(HashSet<Long>()) { it.releaseId } + release
                val records = radarCollection.observeSummaries().first().filter { it.releaseId in wanted }.associateBy { it.releaseId }
                com.ilsecondodasinistra.discography.core.ui.RadarData(radar, records)
            },
            open = { backStack.add(RadarKey(it)) },
        )
    }
    val pathLinks = remember { com.ilsecondodasinistra.discography.core.ui.PathLinks { backStack.add(PathKey(startRelease = it)) } }
    // A genre or style chip of the detail: back to the Lista tab, filtered on it (Home applies it and clears the request).
    val genreLinks = remember {
        com.ilsecondodasinistra.discography.core.ui.GenreLinks {
            backStack.retainAll { key -> key == HomeKey }
            requestedTab = HomeTab.Collection
            requestedGenre = it
        }
    }
    val timelineLinks = remember {
        com.ilsecondodasinistra.discography.core.ui.TimelineLinks { backStack.add(TimelineKey(it.kind)) }
    }

    // The card of what is playing: shown after a recognition and when the turning record of the home is tapped.
    val playingCard = remember { com.ilsecondodasinistra.discography.core.ui.PlayingCardController() }
    // Going to another screen closes the card: it must not follow the user around.
    LaunchedEffect(backStack.lastOrNull()) { playingCard.hide() }
    SharedTransitionLayout {
        CompositionLocalProvider(
            LocalSharedTransitionScope provides this,
            LocalNowPlaying provides nowPlaying,
            LocalPurchaseActions provides purchases,
            LocalWishlist provides wishlist,
            LocalLive provides live,
            com.ilsecondodasinistra.discography.core.ui.LocalMoods provides moods,
            com.ilsecondodasinistra.discography.core.ui.LocalRecognition provides recognition,
            com.ilsecondodasinistra.discography.core.ui.LocalPlayingCard provides playingCard,
            LocalCreditLookup provides creditLookup,
            com.ilsecondodasinistra.discography.core.ui.LocalLyrics provides lyricsLinks,
            com.ilsecondodasinistra.discography.core.ui.LocalTimelineLinks provides timelineLinks,
            com.ilsecondodasinistra.discography.core.ui.LocalPathLinks provides pathLinks,
            com.ilsecondodasinistra.discography.core.ui.LocalRadarLinks provides radarLinks,
            com.ilsecondodasinistra.discography.core.ui.LocalGenreLinks provides genreLinks,
        ) {
            NavDisplay(
                backStack = backStack,
                onBack = onBack,
                sharedTransitionScope = this,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                transitionSpec = {
                    BackGesture.dragging = false
                    (fadeIn(tween(350)) + scaleIn(tween(350), initialScale = 0.94f)) togetherWith fadeOut(tween(250))
                },
                popTransitionSpec = {
                    BackGesture.dragging = false
                    fadeIn(tween(300)) togetherWith (fadeOut(tween(300)) + scaleOut(tween(300), targetScale = 0.94f))
                },
                predictivePopTransitionSpec = {
                    BackGesture.dragging = true
                    fadeIn() togetherWith (fadeOut() + scaleOut(targetScale = 0.9f))
                },
                entryProvider = entryProvider {
                    entry<HomeKey> {
                        HomeScreen(
                            onRecordClick = openRecord,
                            onArtistClick = openArtist,
                            onSeparationClick = openSeparation,
                            onImageClick = openImage,
                            onSettingsClick = { backStack.add(SettingsKey()) },
                            onKpiSettings = { backStack.add(KpisKey(it)) },
                            onHistoryClick = { backStack.add(ListeningHistoryKey(it.encode())) },
                            onPathOpen = { resume, genre -> backStack.add(PathKey(resume = resume, genre = genre)) },
                            onPathInside = { genres, moods ->
                                backStack.add(PathKey(genre = genres.joinToString("|"), moods = moods.joinToString(",") { it.name }))
                            },
                            onTrendClick = { backStack.add(TrendKey) },
                            onVinylStoryClick = { backStack.add(VinylStoryKey(it.encode())) },
                            onAddClick = { backStack.add(AddReleaseKey()) },
                            onWishlistClick = { backStack.add(WishlistKey) },
                            onWallClick = { backStack.add(WallKey(it)) },
                            onQuizClick = { backStack.add(QuizKey()) },
                            onLyricsSearchClick = { backStack.add(com.ilsecondodasinistra.discography.feature.detail.LyricsSearchKey()) },
                            requestedTab = requestedTab,
                            onTabRequestHandled = { requestedTab = null },
                            requestedGenre = requestedGenre,
                            onGenreRequestHandled = { requestedGenre = null },
                        )
                    }
                    detailEntries(
                        onBack = onBack,
                        onArtistClick = openArtist,
                        onRecordClick = openRecord,
                        onSeparationClick = openSeparation,
                        onImageClick = openImage,
                        isCovered = { key -> key in backStack && backStack.lastOrNull() != key },
                    )
                    artistEntry(
                        onBack = onBack,
                        onRecordClick = openRecord,
                        onArtistClick = openArtist,
                        onKpiSettings = { backStack.add(KpisKey(KpiScreen.Artist)) },
                        onSeparationClick = openSeparation,
                    )
                    addReleaseEntry(
                        onBack = onBack,
                        // Replace the add screen with the new record's detail: back returns to the list.
                        onAdded = { key ->
                            backStack.removeLastOrNull()
                            backStack.add(DetailKey(key))
                        },
                    )
                    settingsEntry(
                        onBack = onBack,
                        onStatsClick = { backStack.add(ListeningStatsKey) },
                        onSeparationClick = { backStack.add(SeparationKey()) },
                        onQuizClick = { backStack.add(QuizKey()) },
                        onQuizSettingsClick = { backStack.add(QuizSettingsKey) },
                        onLyricsSearchClick = { backStack.add(com.ilsecondodasinistra.discography.feature.detail.LyricsSearchKey()) },
                        onRecognitionHistoryClick = { backStack.add(com.ilsecondodasinistra.discography.feature.listeningstats.RecognitionHistoryKey) },
                    )
                    recognitionHistoryEntry(onBack = onBack, onRecordClick = openRecord)
                    lyricsSearchEntry(
                        onBack = onBack,
                        onRecordClick = openRecord,
                        onOpen = { key, position, line -> backStack.add(com.ilsecondodasinistra.discography.feature.detail.LyricsKey(key, position, line)) },
                    )
                    quizEntries(
                        onBack = onBack,
                        onHistoryClick = { backStack.add(QuizHistoryKey) },
                        onRecordClick = openRecord,
                        onArtistClick = openArtist,
                        onSeparationClick = openSeparation,
                    )
                    separationEntry(onBack = onBack, onRecordClick = openRecord, onArtistClick = openArtist)
                    pathEntry(onBack = onBack, onRecordClick = openRecord)
                    radarEntry(
                        onBack = onBack,
                        onRecordClick = openRecord,
                        onStartPath = { release, orbit -> backStack.add(PathKey(startRelease = release, orbit = orbit)) },
                        onOpenPath = { resume -> backStack.add(PathKey(resume = resume)) },
                    )
                    listeningStatsEntry(
                        onBack = onBack,
                        onRecordClick = openRecord,
                        onArtistClick = openArtist,
                        onSeparationClick = openSeparation,
                        onKpiSettings = { backStack.add(KpisKey(KpiScreen.Listening)) },
                        onHistoryClick = { backStack.add(ListeningHistoryKey(it.encode())) },
                        onTrendClick = { backStack.add(TrendKey) },
                        onVinylStoryClick = { backStack.add(VinylStoryKey(it.encode())) },
                    )
                    trendEntry(onBack = onBack)
                    vinylStoryEntry(onBack = onBack)
                    listeningHistoryEntry(onBack = onBack, onRecordClick = openRecord)
                    entry<TimelineKey> { key ->
                        TimelineScreen(key, koinViewModel(parameters = { org.koin.core.parameter.parametersOf(key.kind) }), onBack, openRecord)
                    }
                    kpisEntry(onBack = onBack)
                    wallEntry(onBack = onBack, onRecordClick = openRecord)
                    wishlistEntry(onBack = onBack, onRecordClick = openRecord, onArtistClick = openArtist)
                },
            )
            // "Riconosci il disco": the listening sheet, the choice among several records, the notices.
            com.ilsecondodasinistra.discography.core.ui.RecognizeOnRequest(recognizeRequested) { recognizeRequested = false }
            com.ilsecondodasinistra.discography.core.ui.TurntableHost()
            com.ilsecondodasinistra.discography.feature.paths.PathNextHost(
                visible = backStack.lastOrNull() !is PathKey,
                onOpen = { backStack.add(PathKey(resume = it)) },
            )
            com.ilsecondodasinistra.discography.core.ui.PlayingCardHost(
                playingCard, openRecord = openRecord,
                recordOnScreen = (backStack.lastOrNull() as? DetailKey)?.recordKey,
            )
            com.ilsecondodasinistra.discography.core.ui.RecognitionHost(onHistoryClick = { backStack.add(com.ilsecondodasinistra.discography.feature.listeningstats.RecognitionHistoryKey) })
        }
    }
}

private val HomeTab.label: StringResource
    get() = when (this) {
        HomeTab.Collection -> Res.string.tab_collection
        HomeTab.Random -> Res.string.tab_random
        HomeTab.Stats -> Res.string.tab_stats
        HomeTab.Spending -> Res.string.tab_spending
        HomeTab.Overview -> Res.string.tab_overview
        HomeTab.Statistics -> Res.string.tab_statistics
    }

private val HomeTab.icon: ImageVector
    get() = when (this) {
        HomeTab.Collection -> Icons.Rounded.Album
        HomeTab.Random -> Icons.Rounded.Shuffle
        HomeTab.Stats -> Icons.Rounded.BarChart
        HomeTab.Spending -> Icons.Rounded.Euro
        HomeTab.Overview -> Icons.Rounded.PieChart
        HomeTab.Statistics -> Icons.Rounded.Insights
    }

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun HomeScreen(
    onRecordClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onKpiSettings: (KpiScreen) -> Unit,
    onHistoryClick: (HistoryPeriod) -> Unit,
    onPathOpen: (Long, String) -> Unit,
    onPathInside: (genres: List<String>, moods: List<com.ilsecondodasinistra.discography.core.model.Mood>) -> Unit,
    onTrendClick: () -> Unit,
    onVinylStoryClick: (StorySpan) -> Unit,
    onAddClick: () -> Unit,
    onWishlistClick: () -> Unit,
    onWallClick: (List<String>) -> Unit,
    onQuizClick: () -> Unit,
    onLyricsSearchClick: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onImageClick: (String, Int) -> Unit,
    requestedTab: HomeTab?,
    onTabRequestHandled: () -> Unit,
    requestedGenre: String?,
    onGenreRequestHandled: () -> Unit,
) {
    // null = the first tab of the bar.
    var tabName by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(requestedTab) {
        val wanted = requestedTab ?: return@LaunchedEffect
        // A tab that is hidden falls back to the first one below.
        tabName = wanted.name
        onTabRequestHandled()
    }
    // The order is a setting; Ascolti and Schei are optional too. A saved selection falls back to the first tab when hidden.
    val nowPlaying = LocalNowPlaying.current
    val tabs = nowPlaying.tabOrder.filter {
        when (it) {
            HomeTab.Stats -> nowPlaying.statsTab || nowPlaying.pathsTab
            // "Raggruppa statistiche": Schei and Collezione move into the one "Statistiche" tab.
            HomeTab.Spending -> nowPlaying.spendingTab && !nowPlaying.groupStats
            HomeTab.Overview -> nowPlaying.overviewTab && !nowPlaying.groupStats
            HomeTab.Statistics -> nowPlaying.groupStats
            else -> true
        }
    }
    val firstTab = tabs.first()
    val tab = tabs.firstOrNull { it.name == tabName } ?: firstTab
    // Another tab: the card of what is playing goes away.
    val playingCard = com.ilsecondodasinistra.discography.core.ui.LocalPlayingCard.current
    LaunchedEffect(tab) { playingCard?.hide() }
    // Each tab keeps its own saved state (scroll position…) while the other one is shown.
    val tabStates = rememberSaveableStateHolder()
    // Tapping "Lista" again scrolls the collection back to the top.
    val collectionScrollToTop = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    // Back from another tab goes to the first one; only back from the first tab leaves the app.
    BackHandler(enabled = tab != firstTab) { tabName = null }
    val haze = rememberHazeState()
    var barHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalHazeState provides haze) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val padding = PaddingValues(bottom = barHeight)
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
                label = "homeTab",
            ) { current ->
                tabStates.SaveableStateProvider(current.name) {
                    when (current) {
                        HomeTab.Collection -> CollectionScreen(
                            viewModel = koinViewModel(),
                            onRecordClick = onRecordClick,
                            onArtistClick = onArtistClick,
                            onSettingsClick = onSettingsClick,
                            onAddClick = onAddClick,
                            onWishlistClick = onWishlistClick,
                            onWallClick = onWallClick,
                            onQuizClick = onQuizClick,
                            onLyricsSearchClick = onLyricsSearchClick,
                            contentPadding = padding,
                            scrollToTop = collectionScrollToTop,
                            requestedGenre = requestedGenre,
                            onGenreRequestHandled = onGenreRequestHandled,
                            onPathClick = onPathInside,
                        )
                        HomeTab.Stats -> ListeningHomeTab(
                            statsOn = nowPlaying.statsTab,
                            pathsOn = nowPlaying.pathsTab,
                            onPathOpen = onPathOpen,
                            onRecordClick = onRecordClick,
                            onArtistClick = onArtistClick,
                            onSeparationClick = onSeparationClick,
                            onKpiSettings = { onKpiSettings(KpiScreen.Listening) },
                            onHistoryClick = onHistoryClick,
                            onTrendClick = onTrendClick,
                            onVinylStoryClick = onVinylStoryClick,
                            contentPadding = padding,
                        )
                        HomeTab.Spending -> SpendingTab(
                            onRecordClick = onRecordClick,
                            onKpiSettings = { onKpiSettings(KpiScreen.Spending) },
                            contentPadding = padding,
                        )
                        HomeTab.Overview -> OverviewTab(
                            onRecordClick = onRecordClick,
                            onArtistClick = onArtistClick,
                            onSeparationClick = onSeparationClick,
                            onKpiSettings = { onKpiSettings(KpiScreen.Overview) },
                            contentPadding = padding,
                        )
                        HomeTab.Statistics -> StatisticsTab(
                            onRecordClick = onRecordClick,
                            onArtistClick = onArtistClick,
                            onSeparationClick = onSeparationClick,
                            onKpiSettings = onKpiSettings,
                            contentPadding = padding,
                        )
                        HomeTab.Random -> RandomScreen(
                            viewModel = koinViewModel(),
                            onArtistClick = onArtistClick,
                            onRecordClick = onRecordClick,
                            onSeparationClick = onSeparationClick,
                            onQuizClick = onQuizClick,
                            onImageClick = onImageClick,
                            contentPadding = padding,
                        )
                    }
                }
            }
            NavigationBar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { barHeight = with(density) { it.height.toDp() } }
                    // A spinning disc in the list, in Random or the turning logo in a page title would make the blur be drawn again every frame.
                    .glass(haze, blur = nowPlaying.nowPlaying == null),
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
            ) {
                tabs.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = {
                            if (tab == item) {
                                if (item == HomeTab.Collection) collectionScrollToTop.tryEmit(Unit)
                            } else {
                                tabName = item.name
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(stringResource(item.label)) },
                    )
                }
            }
        }
    }
}

private fun navConfiguration() = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(HomeKey::class)
            subclass(DetailKey::class)
            subclass(GalleryKey::class)
            subclass(com.ilsecondodasinistra.discography.feature.detail.LyricsKey::class)
            subclass(com.ilsecondodasinistra.discography.feature.detail.LyricsSearchKey::class)
            subclass(ArtistKey::class)
            subclass(AddReleaseKey::class)
            subclass(WishlistKey::class)
            subclass(WallKey::class)
            subclass(QuizKey::class)
            subclass(QuizHistoryKey::class)
            subclass(QuizSettingsKey::class)
            subclass(KpisKey::class)
            subclass(SeparationKey::class)
            subclass(PathKey::class)
            subclass(RadarKey::class)
            subclass(ListeningStatsKey::class)
            subclass(TrendKey::class)
            subclass(VinylStoryKey::class)
            subclass(TimelineKey::class)
            subclass(ListeningHistoryKey::class)
            subclass(com.ilsecondodasinistra.discography.feature.listeningstats.RecognitionHistoryKey::class)
            subclass(SettingsKey::class)
        }
    }
}
